package com.licenta.securecommerce.controller;

import com.licenta.securecommerce.model.*;
import com.licenta.securecommerce.repository.CartItemRepository;
import com.licenta.securecommerce.repository.ReviewRepository;
import com.licenta.securecommerce.repository.StoreSettingsRepository;
import com.licenta.securecommerce.repository.UserRepository;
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
import java.security.Principal;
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

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    StoreSettingsRepository storeSettingsRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private com.licenta.securecommerce.repository.VoucherRepository voucherRepository;

    // Metodă privată pentru a verifica rapid dacă site-ul e în mentenanță
    private boolean isMaintenanceActive() {
        StoreSettings settings = storeSettingsRepository.findById(1).orElseGet(StoreSettings::new);
        return settings.getMaintenanceMode() != null && settings.getMaintenanceMode();
    }

    @GetMapping({"/", "/shop"})
    public String shop(Model model, Principal principal) {
        if (isMaintenanceActive()) return "maintenance"; // CHECK MENTENANȚĂ

        model.addAttribute("categories", categoryService.getAllCategoryExcludingStickers());
        model.addAttribute("products", productService.getAllProductExcludingStickers());

        int cartCount = 0;
        if (principal != null) {
            User user = userRepository.findUserByEmail(principal.getName()).orElse(null);
            if (user != null) {
                cartCount = cartItemRepository.findAllByUser(user).size();
            }
        }
        model.addAttribute("cartCount", cartCount);

        return "shop";
    }

    @GetMapping("/shop/category/{id}")
    public String shopByCategory(Model model, @PathVariable int id, Principal principal) {
        if (isMaintenanceActive()) return "maintenance"; // CHECK MENTENANȚĂ

        model.addAttribute("categories", categoryService.getAllCategoryExcludingStickers());
        model.addAttribute("products", productService.getAllProductsByCategoryId(id));

        int cartCount = 0;
        if (principal != null) {
            User user = userRepository.findUserByEmail(principal.getName()).orElse(null);
            if (user != null) {
                cartCount = cartItemRepository.findAllByUser(user).size();
            }
        }
        model.addAttribute("cartCount", cartCount);

        return "shop";
    }

    @GetMapping("/shop/viewproduct/{id}")
    public String viewProduct(Model model, @PathVariable long id, Principal principal) {
        if (isMaintenanceActive()) return "maintenance"; // CHECK MENTENANȚĂ

        Product product = productService.getProductById(id).get();
        List<Product> stickers = productService.getAllStickers();

        Map<String, List<Product>> stickersByCategory = stickers.stream()
                .collect(Collectors.groupingBy(p -> p.getCategory().getName()));

        StoreSettings settings = storeSettingsRepository.findById(1).orElseGet(StoreSettings::new);
        double taxaPersonalizare = settings.getPersonalizationFee();

        double finalPrice = product.getPrice();
        if (!stickers.isEmpty()) {
            finalPrice += taxaPersonalizare;
        }

        List<com.licenta.securecommerce.model.Review> reviews = reviewRepository.findByProductId(id);
        double averageRating = 0.0;

        if (reviews != null && !reviews.isEmpty()) {
            double sum = 0;
            for (com.licenta.securecommerce.model.Review r : reviews) {
                sum += r.getRating();
            }
            averageRating = sum / reviews.size();
            averageRating = Math.round(averageRating * 10.0) / 10.0;
        }

        int cartCount = 0;
        if (principal != null) {
            User user = userRepository.findUserByEmail(principal.getName()).orElse(null);
            if (user != null) {
                cartCount = cartItemRepository.findAllByUser(user).size();
            }
        }

        model.addAttribute("product", product);
        model.addAttribute("finalPrice", finalPrice);
        model.addAttribute("stickersByCategory", stickersByCategory);
        model.addAttribute("personalizationFee", taxaPersonalizare);
        model.addAttribute("cartCount", cartCount);
        model.addAttribute("favoritesCount", GlobalData.favorites.size());
        model.addAttribute("reviews", reviews);
        model.addAttribute("averageRating", averageRating);

        boolean isFavorite = GlobalData.favorites.stream().anyMatch(p -> p.getId().equals(id));
        model.addAttribute("isFavorite", isFavorite);

        return "viewProduct";
    }

    @PostMapping("/shop/viewproduct/{id}/review")
    public String addReview(@PathVariable Long id,
                            @RequestParam String authorName,
                            @RequestParam int rating,
                            @RequestParam String comment) {

        Product product = productService.getProductById(id).orElseThrow();

        com.licenta.securecommerce.model.Review review = new com.licenta.securecommerce.model.Review();
        review.setAuthorName(authorName);
        review.setRating(rating);
        review.setComment(comment);
        review.setProduct(product);

        reviewRepository.save(review);

        return "redirect:/shop/viewproduct/" + id;
    }

    @PostMapping("/addToCart/{id}")
    public String addToCart(@PathVariable Long id,
                            @RequestParam("size") String size,
                            @RequestParam(value = "customImageBase64", required = false) String customImageBase64,
                            Principal principal) throws IOException {

        if (principal == null) {
            return "redirect:/login";
        }

        String email = principal.getName();
        User user = userRepository.findUserByEmail(email).orElseThrow(() -> new RuntimeException("Utilizatorul nu a fost găsit"));
        Product product = productService.getProductById(id).get();

        CartItem cartItem = new CartItem();
        cartItem.setProduct(product);
        cartItem.setUser(user);
        cartItem.setSize(size);
        cartItem.setQuantity(1);

        if (customImageBase64 != null && !customImageBase64.isEmpty()) {
            Path produsFinalPath = Paths.get(AdminController.uploadDir, "produsFinal");
            if (!Files.exists(produsFinalPath)) {
                Files.createDirectories(produsFinalPath);
            }

            String base64Image = customImageBase64.split(",")[1];
            byte[] imageBytes = Base64.getDecoder().decode(base64Image);
            String newImageName = UUID.randomUUID().toString() + ".png";

            Path path = Paths.get(AdminController.uploadDir, "produsFinal", newImageName);
            Files.write(path, imageBytes);

            cartItem.setCustomImageBase64("produsFinal/" + newImageName);
        }

        cartItemRepository.save(cartItem);

        return "redirect:/cart";
    }

    @GetMapping("/cart/removeItem/{id}")
    public String cartItemRemove(@PathVariable Long id) {
        cartItemRepository.deleteById(id);
        return "redirect:/cart";
    }

    @GetMapping("/cart/updateQuantity/{id}")
    public String updateCartQuantity(@PathVariable Long id, @RequestParam("action") String action) {
        CartItem cartItem = cartItemRepository.findById(id).orElse(null);
        if (cartItem != null) {
            if ("increase".equals(action)) {
                cartItem.setQuantity(cartItem.getQuantity() + 1);
            } else if ("decrease".equals(action) && cartItem.getQuantity() > 1) {
                cartItem.setQuantity(cartItem.getQuantity() - 1);
            }
            cartItemRepository.save(cartItem);
        }
        return "redirect:/cart";
    }

    @GetMapping("/favorites")
    public String getFavorites(Model model, Principal principal) {
        if (isMaintenanceActive()) return "maintenance"; // CHECK MENTENANȚĂ

        int cartCount = 0;
        if (principal != null) {
            User user = userRepository.findUserByEmail(principal.getName()).orElse(null);
            if (user != null) {
                cartCount = cartItemRepository.findAllByUser(user).size();
            }
        }

        model.addAttribute("cartCount", cartCount);
        model.addAttribute("favorites", GlobalData.favorites);
        return "favorites";
    }

    @GetMapping("/favorites/remove/{id}")
    public String removeFavoriteItem(@PathVariable Long id) {
        GlobalData.favorites.removeIf(p -> p.getId().equals(id));
        return "redirect:/favorites";
    }

    @PostMapping("/favorites/toggle/{id}")
    public String toggleFavorite(@PathVariable Long id) {
        Product product = productService.getProductById(id).orElseThrow();

        boolean exists = GlobalData.favorites.stream().anyMatch(p -> p.getId().equals(id));

        if (exists) {
            GlobalData.favorites.removeIf(p -> p.getId().equals(id));
        } else {
            GlobalData.favorites.add(product);
        }

        return "redirect:/shop/viewproduct/" + id;
    }


    // ==========================================
    // LOGICĂ VOUCHERE
    // ==========================================
    @PostMapping("/cart/apply-voucher")
    public String applyVoucher(@RequestParam("promoCode") String code, jakarta.servlet.http.HttpSession session, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        java.util.Optional<com.licenta.securecommerce.model.Voucher> voucherOpt = voucherRepository.findByCode(code.toUpperCase().trim());

        if (voucherOpt.isPresent()) {
            session.setAttribute("appliedVoucher", voucherOpt.get());
            redirectAttributes.addFlashAttribute("successMessage", "Codul promoțional a fost aplicat cu succes!");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Acest cod promoțional este invalid sau a expirat.");
        }
        return "redirect:/cart";
    }

    @GetMapping("/cart/remove-voucher")
    public String removeVoucher(jakarta.servlet.http.HttpSession session) {
        session.removeAttribute("appliedVoucher");
        return "redirect:/cart";
    }

    // ==========================================
    // CHECKOUT & COȘ (ACTUALIZATE CU VOUCHERE ȘI LIVRARE)
    // ==========================================
    @GetMapping("/cart")
    public String cartGet(Model model, Principal principal, jakarta.servlet.http.HttpSession session) {
        if (isMaintenanceActive()) return "maintenance";

        if (principal == null) { return "redirect:/login"; }

        User user = userRepository.findUserByEmail(principal.getName()).orElseThrow();
        List<CartItem> cartItems = cartItemRepository.findAllByUser(user);

        // 1. Calculăm subtotalul inițial
        double total = cartItems.stream().mapToDouble(item -> item.getProduct().getPrice() * item.getQuantity()).sum();
        double discountAmount = 0.0;

        // 2. Aplicăm reducerea dacă există un voucher în sesiune
        com.licenta.securecommerce.model.Voucher appliedVoucher = (com.licenta.securecommerce.model.Voucher) session.getAttribute("appliedVoucher");
        if (appliedVoucher != null) {
            discountAmount = (total * appliedVoucher.getDiscountPercentage()) / 100.0;
            total = total - discountAmount;
            model.addAttribute("appliedVoucher", appliedVoucher);
            model.addAttribute("discountAmount", discountAmount);
        }

        model.addAttribute("cartCount", cartItems.size());
        model.addAttribute("total", total);
        model.addAttribute("cart", cartItems);

        return "cart";
    }

    @GetMapping("/checkout")
    public String checkout(Model model, Principal principal, jakarta.servlet.http.HttpSession session) {
        if (isMaintenanceActive()) return "maintenance";
        if (principal == null) { return "redirect:/login"; }

        User user = userRepository.findUserByEmail(principal.getName()).orElseThrow();
        List<CartItem> cartItems = cartItemRepository.findAllByUser(user);

        double total = cartItems.stream().mapToDouble(item -> item.getProduct().getPrice() * item.getQuantity()).sum();
        double discountAmount = 0.0;

        com.licenta.securecommerce.model.Voucher appliedVoucher = (com.licenta.securecommerce.model.Voucher) session.getAttribute("appliedVoucher");
        if (appliedVoucher != null) {
            discountAmount = (total * appliedVoucher.getDiscountPercentage()) / 100.0;
            total = total - discountAmount;
            model.addAttribute("appliedVoucher", appliedVoucher);
            model.addAttribute("discountAmount", discountAmount);
        }

        model.addAttribute("total", total);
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
            @RequestParam(value = "telefon", required = false, defaultValue = "Fără telefon") String telefon,
            Principal principal, jakarta.servlet.http.HttpSession session) {

        if (principal == null) { return "redirect:/login"; }

        User user = userRepository.findUserByEmail(principal.getName()).orElseThrow();
        List<CartItem> cartItems = cartItemRepository.findAllByUser(user);

        if (cartItems.isEmpty()) { return "redirect:/cart"; }

        Order newOrder = new Order();
        newOrder.setCustomerName((nume + " " + firstName + " " + prenume + " " + lastName).trim());
        newOrder.setEmail(telefon);
        newOrder.setAddress((adresa + " " + address).trim());

        // Calculăm suma de plată incluzând VOUCHERUL și LIVRAREA
        double total = cartItems.stream().mapToDouble(item -> item.getProduct().getPrice() * item.getQuantity()).sum();

        StringBuilder details = new StringBuilder();
        com.licenta.securecommerce.model.Voucher appliedVoucher = (com.licenta.securecommerce.model.Voucher) session.getAttribute("appliedVoucher");
        if (appliedVoucher != null) {
            double discountAmount = (total * appliedVoucher.getDiscountPercentage()) / 100.0;
            total = total - discountAmount;
            details.append("[Voucher ").append(appliedVoucher.getCode()).append(" aplicat] ");
            session.removeAttribute("appliedVoucher"); // Consumăm voucherul
        }

        StoreSettings settings = storeSettingsRepository.findById(1).orElseGet(StoreSettings::new);
        if (total < settings.getFreeDeliveryThreshold()) {
            total += settings.getStandardDeliveryFee(); // Adăugăm transportul
        }

        newOrder.setTotalAmount(total);

        String mainDesignImage = null;
        for (CartItem item : cartItems) {
            details.append(item.getProduct().getName()).append(" (").append(item.getSize()).append(") | ");
            if (item.getCustomImageBase64() != null && mainDesignImage == null) {
                mainDesignImage = item.getCustomImageBase64();
            }
        }

        newOrder.setOrderDetails(details.toString());
        newOrder.setCustomDesignImage(mainDesignImage);

        orderService.saveOrder(newOrder);
        cartItemRepository.deleteAll(cartItems);

        return "redirect:/shop?orderSuccess=true";
    }

    // ==========================================
    // INTEGRARE AI + SCUT DE SECURITATE (BLACKLIST)
    // ==========================================
    @PostMapping("/api/ai/generate")
    @ResponseBody
    public ResponseEntity<Map<String, String>> generateAiDesignExternal(@RequestBody Map<String, String> payload) {
        String prompt = payload.get("prompt");
        StoreSettings settings = storeSettingsRepository.findById(1).orElseGet(StoreSettings::new);

        // 1. SCUTUL AI: Verificăm promptul pentru cuvinte interzise
        if (settings.getAiBlacklistedWords() != null && !settings.getAiBlacklistedWords().isEmpty()) {
            String[] blacklistedWords = settings.getAiBlacklistedWords().split(",");
            String userPromptLower = prompt.toLowerCase();

            for (String badWord : blacklistedWords) {
                String cleanWord = badWord.trim().toLowerCase();
                if (!cleanWord.isEmpty() && userPromptLower.contains(cleanWord)) {
                    // Oprim procesul și returnăm o eroare frontend-ului
                    Map<String, String> errorResponse = new HashMap<>();
                    errorResponse.put("error", "Atentie! Termenul '" + cleanWord + "' incalca politicile noastre de siguranta si drepturi de autor.");
                    return ResponseEntity.status(403).body(errorResponse);
                }
            }
        }

        // 2. Dacă a trecut de scut, îmbunătățim promptul și apelăm API-ul
        String enhancedPrompt = "digital art, vector graphics, " + prompt + ", clean white background, high quality, masterpiece";

        try {
            String hfToken = settings.getHfApiToken();
            String apiUrl = "https://router.huggingface.co/hf-inference/models/black-forest-labs/FLUX.1-schnell";

            URL url = new URL(apiUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(25000);
            conn.setReadTimeout(90000);
            conn.setRequestProperty("Authorization", "Bearer " + hfToken);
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