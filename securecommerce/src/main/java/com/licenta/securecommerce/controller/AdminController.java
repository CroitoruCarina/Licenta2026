package com.licenta.securecommerce.controller;

import com.licenta.securecommerce.model.Category;
import com.licenta.securecommerce.model.Product;
import com.licenta.securecommerce.service.CategoryService;
import com.licenta.securecommerce.service.OrderService;
import com.licenta.securecommerce.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

@Controller
public class AdminController {

    // Locația unde se vor salva pozele pe hard-ul tău
    public static String uploadDir = System.getProperty("user.dir") + "/src/main/resources/static/productImages";

    @Autowired
    CategoryService categoryService;

    @Autowired
    ProductService productService;

    @Autowired
    OrderService orderService;

    @GetMapping("/admin")
    public String adminHome(Model model) {
        // Statisticile generale
        model.addAttribute("totalUsers", userRepository.count());
        model.addAttribute("totalAlerts", securityLogService.getAllLogs().size());

        java.util.List<com.licenta.securecommerce.model.Order> comenzi = orderService.getAllOrders();
        model.addAttribute("totalOrders", comenzi.size());

        double totalRevenue = comenzi.stream().mapToDouble(com.licenta.securecommerce.model.Order::getTotalAmount).sum();
        model.addAttribute("totalRevenue", totalRevenue);

        // =========================================================
        // NOU: LOGICA PENTRU GRAFICUL DINAMIC DE VÂNZĂRI (Ultimele 7 zile)
        // =========================================================
        java.util.List<Double> salesData = new java.util.ArrayList<>();
        java.util.List<String> daysLabels = new java.util.ArrayList<>();

        java.time.LocalDate azi = java.time.LocalDate.now();
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM");

        for (int i = 6; i >= 0; i--) {
            java.time.LocalDate dataCurenta = azi.minusDays(i);
            daysLabels.add(dataCurenta.format(formatter)); // Generează etichete de tipul "28/03"

            double incasariZi = 0;
            for (com.licenta.securecommerce.model.Order comanda : comenzi) {
                // Adunăm sumele doar dacă comanda este plasată în ziua curentă din loop
                if (comanda.getOrderDate() != null && comanda.getOrderDate().toLocalDate().equals(dataCurenta)) {
                    incasariZi += comanda.getTotalAmount();
                }
            }
            salesData.add(incasariZi); // Adăugăm suma calculată pentru ziua respectivă
        }

        // Trimitem listele către HTML
        model.addAttribute("salesData", salesData);
        model.addAttribute("daysLabels", daysLabels);

        return "adminHome";
    }

    // --- METODA MAGICĂ DE IMPORT AUTOMAT ---
    @GetMapping("/admin/import-stickere")
    public String importStickereDinFoldere() {
        File rootDir = new File(uploadDir);
        File[] directoryListing = rootDir.listFiles();

        if (directoryListing != null) {
            for (File subFolder : directoryListing) {
                // Verificăm dacă este folder (ex: Animale, Flori, Inimi)
                if (subFolder.isDirectory()) {
                    String categoryName = subFolder.getName();

                    // 1. Căutăm categoria în baza de date sau o creăm dacă nu există
                    // Folosim stream pentru a găsi categoria după nume în lista de categorii existente
                    Category category = categoryService.getAllCategory().stream()
                            .filter(c -> c.getName().equalsIgnoreCase(categoryName))
                            .findFirst()
                            .orElseGet(() -> {
                                Category newCat = new Category();
                                newCat.setName(categoryName);
                                categoryService.addCategory(newCat);
                                return newCat;
                            });

                    // 2. Scanăm pozele din interiorul folderului
                    File[] images = subFolder.listFiles();
                    if (images != null) {
                        for (File imageFile : images) {
                            if (imageFile.isFile() && (imageFile.getName().endsWith(".png") || imageFile.getName().endsWith(".jpg"))) {

                                // Verificăm dacă produsul există deja (după numele imaginii) ca să nu-l dublăm
                                boolean exists = productService.getAllProduct().stream()
                                        .anyMatch(p -> p.getImageName().equals(categoryName + "/" + imageFile.getName()));

                                if (!exists) {
                                    Product product = new Product();
                                    // Exemplu nume: "Sticker Flori - 123"
                                    String simpleName = imageFile.getName().substring(0, imageFile.getName().lastIndexOf('.'));
                                    product.setName("Sticker " + categoryName + " " + simpleName);
                                    product.setCategory(category);
                                    product.setPrice(10.0);
                                    product.setWeight(0.1);
                                    product.setDescription("Template creativ pentru personalizare din categoria " + categoryName);

                                    // SALVĂM CALEA RELATIVĂ: "Flori/poza.png"
                                    product.setImageName(categoryName + "/" + imageFile.getName());

                                    productService.addProduct(product);
                                }
                            }
                        }
                    }
                }
            }
        }
        return "redirect:/admin/products";
    }

    // --- SECȚIUNEA CATEGORII ---
    @GetMapping("/admin/categories")
    public String getCat(Model model) {
        model.addAttribute("categories", categoryService.getAllCategory());
        return "categories";
    }

    @GetMapping("/admin/categories/add")
    public String getCatAdd(Model model) {
        model.addAttribute("category", new Category());
        return "categoriesAdd";
    }

    @PostMapping("/admin/categories/add")
    public String postCatAdd(@ModelAttribute("category") Category category) {
        categoryService.addCategory(category);
        return "redirect:/admin/categories";
    }

    // --- SECȚIUNEA PRODUSE FIZICE ---
    @GetMapping("/admin/products")
    public String products(Model model) {
        // Aducem DOAR produsele fizice (excludem stickerele)
        model.addAttribute("products", productService.getAllProductExcludingStickers());
        return "products";
    }

    // --- SECȚIUNEA STICKERE ---
    @GetMapping("/admin/stickers")
    public String stickers(Model model) {
        // Aducem DOAR stickerele
        model.addAttribute("products", productService.getAllStickers());
        return "stickers";
    }

    // --- ADAUGĂ PRODUS (Folosit și pentru produse și pentru stickere) ---
    @GetMapping("/admin/products/add")
    public String productAddGet(Model model) {
        Product product = new Product();
        product.setCategory(new Category());

        model.addAttribute("product", product);
        model.addAttribute("categories", categoryService.getAllCategory());
        return "productsAdd";
    }

    @PostMapping("/admin/products/add")
    public String productAddPost(@ModelAttribute("product") Product product,
                                 @RequestParam("productImage") MultipartFile file,
                                 @RequestParam("imgName") String imgName,
                                 @RequestParam(value = "productImage2", required = false) MultipartFile file2,
                                 @RequestParam(value = "imgName2", defaultValue = "") String imgName2,
                                 @RequestParam(value = "productImage3", required = false) MultipartFile file3,
                                 @RequestParam(value = "imgName3", defaultValue = "") String imgName3,
                                 @RequestParam(value = "productImage4", required = false) MultipartFile file4,
                                 @RequestParam(value = "imgName4", defaultValue = "") String imgName4) throws IOException {

        // Setăm categoria corectă
        if (product.getCategory() != null && product.getCategory().getId() != 0) {
            Category categorieReala = categoryService.getAllCategory().stream()
                    .filter(c -> c.getId() == product.getCategory().getId())
                    .findFirst()
                    .orElse(null);
            if (categorieReala != null) {
                product.setCategory(categorieReala);
            }
        }

        // Salvare Poza 1 (Principală)
        if (!file.isEmpty()) {
            String imageUUID = file.getOriginalFilename();
            Files.write(Paths.get(uploadDir, imageUUID), file.getBytes());
            product.setImageName(imageUUID);
        } else {
            product.setImageName(imgName);
        }

        // Salvare Poza 2
        if (file2 != null && !file2.isEmpty()) {
            String imageUUID2 = file2.getOriginalFilename();
            Files.write(Paths.get(uploadDir, imageUUID2), file2.getBytes());
            product.setImageName2(imageUUID2);
        } else {
            product.setImageName2(imgName2.isEmpty() ? null : imgName2);
        }

        // Salvare Poza 3
        if (file3 != null && !file3.isEmpty()) {
            String imageUUID3 = file3.getOriginalFilename();
            Files.write(Paths.get(uploadDir, imageUUID3), file3.getBytes());
            product.setImageName3(imageUUID3);
        } else {
            product.setImageName3(imgName3.isEmpty() ? null : imgName3);
        }

        // Salvare Poza 4
        if (file4 != null && !file4.isEmpty()) {
            String imageUUID4 = file4.getOriginalFilename();
            Files.write(Paths.get(uploadDir, imageUUID4), file4.getBytes());
            product.setImageName4(imageUUID4);
        } else {
            product.setImageName4(imgName4.isEmpty() ? null : imgName4);
        }

        productService.addProduct(product);

        boolean isSticker = product.getCategory() != null &&
                !product.getCategory().getName().equalsIgnoreCase("Tricouri") &&
                !product.getCategory().getName().equalsIgnoreCase("Căni");

        return isSticker ? "redirect:/admin/stickers" : "redirect:/admin/products";
    }

    // --- ȘTERGERE INTELIGENTĂ ---
    @GetMapping("/admin/product/delete/{id}")
    public String deleteProduct(@PathVariable long id) {
        Optional<Product> productOpt = productService.getProductById(id);

        if(productOpt.isPresent()) {
            Product p = productOpt.get();
            // Verificăm dacă produsul pe care îl ștergem este un sticker
            boolean isSticker = p.getCategory() != null &&
                    !p.getCategory().getName().equalsIgnoreCase("Tricouri") &&
                    !p.getCategory().getName().equalsIgnoreCase("Căni");

            productService.removeProductById(id);

            // Dacă am șters un sticker, ne întoarcem pe pagina de stickere. Altfel, pe cea de produse.
            if(isSticker) {
                return "redirect:/admin/stickers";
            }
        }
        return "redirect:/admin/products";
    }

    // --- EDITARE PRODUS ---
    @GetMapping("/admin/product/update/{id}")
    public String updateProductGet(@PathVariable long id, Model model) {
        Optional<Product> productOpt = productService.getProductById(id);
        if(productOpt.isPresent()) {
            model.addAttribute("product", productOpt.get());
            model.addAttribute("categories", categoryService.getAllCategory());
            return "productsAdd";
        }
        return "redirect:/admin/products";
    }

    // --- SECȚIUNEA COMENZI ---
    @GetMapping("/admin/orders")
    public String viewOrders(Model model) {
        model.addAttribute("orders", orderService.getAllOrders());
        return "orders";
    }

    @Autowired
    com.licenta.securecommerce.service.SecurityLogService securityLogService;

    // --- SECȚIUNEA JURNAL SECURITATE ---
    @GetMapping("/admin/security-logs")
    public String securityLogs(Model model) {
        model.addAttribute("logs", securityLogService.getAllLogs());
        return "securityLogs"; // HTML-ul pe care îl creăm la pasul 4
    }

    // Adaugă acest Autowired sus, lângă celelalte (dacă nu îl ai deja)
    @Autowired
    com.licenta.securecommerce.repository.UserRepository userRepository;

    // ==========================================
    // SECTIUNEA GESTIONARE UTILIZATORI
    // ==========================================

    @GetMapping("/admin/users")
    public String getUsers(Model model) {
        // Trimitem lista cu toți clienții către pagina HTML
        model.addAttribute("users", userRepository.findAll());
        return "users";
    }

    @GetMapping("/admin/users/delete/{id}")
    public String deleteUser(@PathVariable int id) {
        // Ștergem utilizatorul pe baza ID-ului
        userRepository.deleteById(id);
        return "redirect:/admin/users";
    }

    @Autowired
    com.licenta.securecommerce.repository.RoleRepository roleRepository;

    // ... (restul codului tau) ...

    @GetMapping("/admin/users/promote/{id}")
    public String promoteUser(@PathVariable int id) {
        // 1. Găsim utilizatorul după ID
        com.licenta.securecommerce.model.User user = userRepository.findById(id).orElse(null);

        if (user != null) {
            // 2. Căutăm rolul de ADMIN în baza de date
            com.licenta.securecommerce.model.Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElseGet(() -> {
                com.licenta.securecommerce.model.Role r = new com.licenta.securecommerce.model.Role();
                r.setName("ROLE_ADMIN");
                return roleRepository.save(r);
            });

            // 3. Îi ștergem rolul vechi și îi dăm rolul de Admin
            java.util.List<com.licenta.securecommerce.model.Role> noileRoluri = new java.util.ArrayList<>();
            noileRoluri.add(adminRole);
            user.setRoles(noileRoluri);

            // 4. Salvăm modificarea
            userRepository.save(user);
        }
        return "redirect:/admin/users"; // Ne întoarcem la tabel
    }

    // Adaugă acest Autowired sus, lângă celelalte
    @Autowired
    com.licenta.securecommerce.repository.StoreSettingsRepository storeSettingsRepository;

    // ==========================================
    // SECȚIUNEA SETĂRI & INTELIGENȚĂ ARTIFICIALĂ
    // ==========================================

    @GetMapping("/admin/settings")
    public String settings(Model model) {
        // Căutăm setările (ID-ul este mereu 1). Dacă nu există, le creăm automat cu valorile default.
        com.licenta.securecommerce.model.StoreSettings settings = storeSettingsRepository.findById(1).orElseGet(() -> {
            com.licenta.securecommerce.model.StoreSettings defaultSettings = new com.licenta.securecommerce.model.StoreSettings();
            return storeSettingsRepository.save(defaultSettings);
        });

        model.addAttribute("settings", settings);
        return "settings"; // Trimite către pagina HTML nouă
    }

    @PostMapping("/admin/settings/update")
    public String updateSettings(@ModelAttribute("settings") com.licenta.securecommerce.model.StoreSettings updatedSettings) {
        // Ne asigurăm că ID-ul rămâne mereu 1 ca să nu creăm rânduri noi din greșeală
        updatedSettings.setId(1);
        storeSettingsRepository.save(updatedSettings);

        return "redirect:/admin?settingsSaved=true";
    }

    // Adaugă acest Autowired sus, lângă celelalte
    @Autowired
    com.licenta.securecommerce.repository.BlackListedIPRepository blacklistedIPRepository;

    // ==========================================
    // SECȚIUNEA BLACKLIST (BLOCARE IP-URI)
    // ==========================================

    @GetMapping("/admin/blacklist")
    public String viewBlacklist(Model model) {
        model.addAttribute("blacklistedIPs", blacklistedIPRepository.findAll());
        return "blacklist";
    }

    @PostMapping("/admin/blacklist/add")
    public String addIpToBlacklist(@RequestParam("ipAddress") String ipAddress,
                                   @RequestParam("reason") String reason) {
        // Dacă IP-ul nu este deja blocat, îl adăugăm
        if (!blacklistedIPRepository.existsByIpAddress(ipAddress)) {
            com.licenta.securecommerce.model.BlackListedIP ban = new com.licenta.securecommerce.model.BlackListedIP();
            ban.setIpAddress(ipAddress);
            ban.setReason(reason);
            blacklistedIPRepository.save(ban);
        }
        return "redirect:/admin/blacklist";
    }

    @GetMapping("/admin/blacklist/remove/{id}")
    public String removeIpFromBlacklist(@PathVariable Long id) {
        blacklistedIPRepository.deleteById(id);
        return "redirect:/admin/blacklist";
    }

    // Adaugă acest Autowired sus, lângă celelalte
    @Autowired
    com.licenta.securecommerce.repository.VoucherRepository voucherRepository;

    // ==========================================
    // SECȚIUNEA VOUCHERE (CODURI REDUCERE)
    // ==========================================

    @GetMapping("/admin/vouchers")
    public String viewVouchers(Model model) {
        model.addAttribute("vouchers", voucherRepository.findAll());
        return "vouchers";
    }

    @PostMapping("/admin/vouchers/add")
    public String addVoucher(@RequestParam("code") String code,
                             @RequestParam("discountPercentage") int discountPercentage) {
        // Verificăm să nu existe deja un voucher cu exact același cod
        if (voucherRepository.findByCode(code.toUpperCase()).isEmpty()) {
            com.licenta.securecommerce.model.Voucher v = new com.licenta.securecommerce.model.Voucher();
            v.setCode(code.toUpperCase().trim()); // Forțăm litere mari și tăiem spațiile
            v.setDiscountPercentage(discountPercentage);
            voucherRepository.save(v);
        }
        return "redirect:/admin/vouchers";
    }

    @GetMapping("/admin/vouchers/delete/{id}")
    public String deleteVoucher(@PathVariable Long id) {
        voucherRepository.deleteById(id);
        return "redirect:/admin/vouchers";
    }
}