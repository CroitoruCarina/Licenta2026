package com.licenta.securecommerce.controller;

import com.licenta.securecommerce.model.Order;
import com.licenta.securecommerce.model.Product;
import com.licenta.securecommerce.model.StoreSettings;
import com.licenta.securecommerce.repository.StoreSettingsRepository;
import com.licenta.securecommerce.service.CategoryService;
import com.licenta.securecommerce.service.OrderService;
import com.licenta.securecommerce.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import com.licenta.securecommerce.global.GlobalData;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
public class ShopController {

    @Autowired
    CategoryService categoryService;

    @Autowired
    ProductService productService;

    @Autowired
    OrderService orderService;

    // --- NOU: Aducem repository-ul pentru setări ---
    @Autowired
    StoreSettingsRepository storeSettingsRepository;

    @GetMapping({"/", "/shop"})
    public String shop(Model model) {
        model.addAttribute("categories", categoryService.getAllCategoryExcludingStickers());
        model.addAttribute("products", productService.getAllProductExcludingStickers());
        model.addAttribute("cartCount", GlobalData.cart.size());
        return "shop";
    }

    @GetMapping("/shop/category/{id}")
    public String shopByCategory(Model model, @PathVariable int id) {
        model.addAttribute("categories", categoryService.getAllCategory());
        model.addAttribute("products", productService.getAllProductsByCategoryId(id));
        model.addAttribute("cartCount", GlobalData.cart.size());
        return "shop";
    }

    @GetMapping("/shop/viewproduct/{id}")
    public String viewProduct(Model model, @PathVariable long id) {
        Product product = productService.getProductById(id).get();
        List<Product> stickers = productService.getAllStickers();

        Map<String, List<Product>> stickersByCategory = stickers.stream()
                .collect(Collectors.groupingBy(p -> p.getCategory().getName()));

        // --- NOU: Citim taxa de personalizare din Baza de Date ---
        StoreSettings settings = storeSettingsRepository.findById(1).orElseGet(StoreSettings::new);
        double taxaPersonalizare = settings.getPersonalizationFee();

        double finalPrice = product.getPrice();
        if (!stickers.isEmpty()) {
            finalPrice += taxaPersonalizare; // Aplicăm taxa dinamică
        }

        model.addAttribute("product", product);
        model.addAttribute("finalPrice", finalPrice);
        model.addAttribute("stickersByCategory", stickersByCategory);
        model.addAttribute("personalizationFee", taxaPersonalizare); // Trimitem taxa către HTML
        model.addAttribute("cartCount", GlobalData.cart.size());

        return "viewProduct";
    }

    @PostMapping("/addToCart/{id}")
    public String addToCart(@PathVariable long id,
                            @RequestParam(value = "customImageBase64", required = false) String customImageBase64,
                            @RequestParam(value = "personalizationPrice", defaultValue = "0") double personalizationPrice) throws IOException {
        Product originalProduct = productService.getProductById(id).get();

        Product cartItem = new Product();
        cartItem.setId(originalProduct.getId());
        cartItem.setName(originalProduct.getName() + " (Personalizat)");

        double finalPrice = originalProduct.getPrice() + personalizationPrice;
        cartItem.setPrice(finalPrice);

        cartItem.setCategory(originalProduct.getCategory());
        cartItem.setWeight(originalProduct.getWeight());
        cartItem.setDescription(originalProduct.getDescription());

        if (customImageBase64 != null && !customImageBase64.isEmpty()) {
            String base64Image = customImageBase64.split(",")[1];
            byte[] imageBytes = Base64.getDecoder().decode(base64Image);
            String newImageName = UUID.randomUUID().toString() + ".png";
            Path path = Paths.get(AdminController.uploadDir, newImageName);
            Files.write(path, imageBytes);
            cartItem.setImageName(newImageName);
        } else {
            cartItem.setImageName(originalProduct.getImageName());
        }

        GlobalData.cart.add(cartItem);
        return "redirect:/shop";
    }

    @GetMapping("/cart")
    public String cartGet(Model model) {
        model.addAttribute("cartCount", GlobalData.cart.size());
        model.addAttribute("total", GlobalData.cart.stream().mapToDouble(Product::getPrice).sum());
        model.addAttribute("cart", GlobalData.cart);
        return "cart";
    }

    @GetMapping("/cart/removeItem/{index}")
    public String cartItemRemove(@PathVariable int index) {
        GlobalData.cart.remove(index);
        return "redirect:/cart";
    }

    @GetMapping("/checkout")
    public String checkout(Model model) {
        model.addAttribute("total", GlobalData.cart.stream().mapToDouble(Product::getPrice).sum());
        return "checkout";
    }

    @PostMapping("/payNow")
    public String payNow(
            @RequestParam(value = "nume", required = false, defaultValue = "") String nume,
            @RequestParam(value = "firstName", required = false, defaultValue = "") String firstName,
            @RequestParam(value = "prenume", required = false, defaultValue = "") String prenume,
            @RequestParam(value = "lastName", required = false, defaultValue = "") String lastName,
            @RequestParam(value = "adresa", required = false, defaultValue = "") String adresa,
            @RequestParam(value = "address", required = false, defaultValue = "") String address,
            @RequestParam(value = "telefon", required = false, defaultValue = "Fără telefon") String telefon) {

        if (GlobalData.cart.isEmpty()) {
            return "redirect:/cart";
        }

        Order newOrder = new Order();

        String numeClient = (nume + " " + firstName + " " + prenume + " " + lastName).trim();
        if (numeClient.isEmpty()) {
            numeClient = "Client Necunoscut";
        }
        newOrder.setCustomerName(numeClient);
        newOrder.setEmail(telefon);

        String adresaFinala = (adresa + " " + address).trim();
        if (adresaFinala.isEmpty()) {
            adresaFinala = "Adresă nespecificată";
        }
        newOrder.setAddress(adresaFinala);
        newOrder.setTotalAmount(GlobalData.cart.stream().mapToDouble(Product::getPrice).sum());

        StringBuilder details = new StringBuilder();
        String mainDesignImage = null;

        for (Product item : GlobalData.cart) {
            details.append(item.getName()).append(" | ");
            if (item.getName().contains("(Personalizat)") && mainDesignImage == null) {
                mainDesignImage = item.getImageName();
            }
        }

        newOrder.setOrderDetails(details.toString());
        newOrder.setCustomDesignImage(mainDesignImage);

        orderService.saveOrder(newOrder);
        GlobalData.cart.clear();

        return "redirect:/shop?orderSuccess=true";
    }

    @PostMapping("/api/ai/generate")
    @ResponseBody
    public ResponseEntity<Map<String, String>> generateAiDesignExternal(@RequestBody Map<String, String> payload) {
        String prompt = payload.get("prompt");
        String enhancedPrompt = "digital art, vector graphics, " + prompt + ", clean white background, high quality, masterpiece";

        try {
            // --- NOU: Citim Token-ul API din Baza de Date ---
            StoreSettings settings = storeSettingsRepository.findById(1).orElseGet(StoreSettings::new);
            String hfToken = settings.getHfApiToken();

            String apiUrl = "https://router.huggingface.co/hf-inference/models/black-forest-labs/FLUX.1-schnell";

            URL url = new URL(apiUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(25000);
            conn.setReadTimeout(90000);
            conn.setRequestProperty("Authorization", "Bearer " + hfToken); // Folosim token-ul dinamic
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            String jsonInputString = "{\"inputs\": \"" + enhancedPrompt + "\"}";

            try(java.io.OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonInputString.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();

            if (responseCode == HttpURLConnection.HTTP_OK) {
                InputStream in = conn.getInputStream();
                byte[] imageBytes = in.readAllBytes();
                in.close();

                String base64Image = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(imageBytes);
                Map<String, String> response = new HashMap<>();
                response.put("imageUrl", base64Image);

                return ResponseEntity.ok(response);
            } else if (responseCode == 503) {
                return ResponseEntity.status(503).build();
            } else {
                return ResponseEntity.status(responseCode).build();
            }

        } catch (Exception e) {
            System.out.println("❌ Eroare tehnică Java: " + e.getMessage());
            return ResponseEntity.status(500).build();
        }
    }
}