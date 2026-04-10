package com.licenta.securecommerce.controller;

import com.licenta.securecommerce.model.Category;
import com.licenta.securecommerce.model.Product;
import com.licenta.securecommerce.model.Role;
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
import java.nio.file.Paths;
import java.util.List;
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

    @Autowired
    com.licenta.securecommerce.service.SecurityLogService securityLogService;

    @Autowired
    com.licenta.securecommerce.repository.UserRepository userRepository;

    @Autowired
    com.licenta.securecommerce.repository.RoleRepository roleRepository;

    @Autowired
    com.licenta.securecommerce.repository.StoreSettingsRepository storeSettingsRepository;

    @Autowired
    com.licenta.securecommerce.repository.BlackListedIPRepository blacklistedIPRepository;

    @Autowired
    com.licenta.securecommerce.repository.VoucherRepository voucherRepository;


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
        // LOGICA PENTRU GRAFICUL DINAMIC DE VÂNZĂRI (Ultimele 7 zile)
        // =========================================================
        java.util.List<Double> salesData = new java.util.ArrayList<>();
        java.util.List<String> daysLabels = new java.util.ArrayList<>();

        java.time.LocalDate azi = java.time.LocalDate.now();
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM");

        for (int i = 6; i >= 0; i--) {
            java.time.LocalDate dataCurenta = azi.minusDays(i);
            daysLabels.add(dataCurenta.format(formatter));

            double incasariZi = 0;
            for (com.licenta.securecommerce.model.Order comanda : comenzi) {
                if (comanda.getOrderDate() != null && comanda.getOrderDate().toLocalDate().equals(dataCurenta)) {
                    incasariZi += comanda.getTotalAmount();
                }
            }
            salesData.add(incasariZi);
        }

        model.addAttribute("salesData", salesData);
        model.addAttribute("daysLabels", daysLabels);

        // =========================================================
        // LOGICA PENTRU GRAFICUL DINAMIC DE SECURITATE (AMENINȚĂRI)
        // =========================================================
        java.util.List<com.licenta.securecommerce.model.SecurityLog> allLogs = securityLogService.getAllLogs();

        // Grupăm logurile după tipul atacului și numărăm câte sunt din fiecare
        java.util.Map<String, Long> attackCounts = allLogs.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        com.licenta.securecommerce.model.SecurityLog::getAttackType,
                        java.util.stream.Collectors.counting()
                ));

        java.util.List<String> securityLabels = new java.util.ArrayList<>(attackCounts.keySet());
        java.util.List<Long> securityData = new java.util.ArrayList<>(attackCounts.values());

        // Măsură de siguranță: Dacă baza de date este goală, punem un placeholder ca să nu dispară graficul
        if(securityLabels.isEmpty()) {
            securityLabels.add("Sistem Curat (0 Atacuri)");
            securityData.add(1L);
        }

        model.addAttribute("securityLabels", securityLabels);
        model.addAttribute("securityData", securityData);

        return "adminHome";
    }

    // --- METODA MAGICĂ DE IMPORT AUTOMAT ---
    @GetMapping("/admin/import-stickere")
    public String importStickereDinFoldere() {
        // Căutăm DOAR în folderul 'stickere'
        File rootDir = new File(uploadDir + "/stickere");
        File[] directoryListing = rootDir.listFiles();

        if (directoryListing != null) {
            for (File subFolder : directoryListing) {
                if (subFolder.isDirectory()) {
                    String categoryName = subFolder.getName();

                    Category category = categoryService.getAllCategory().stream()
                            .filter(c -> c.getName().equalsIgnoreCase(categoryName))
                            .findFirst()
                            .orElseGet(() -> {
                                Category newCat = new Category();
                                newCat.setName(categoryName);
                                categoryService.addCategory(newCat);
                                return newCat;
                            });

                    File[] images = subFolder.listFiles();
                    if (images != null) {
                        for (File imageFile : images) {
                            if (imageFile.isFile() && (imageFile.getName().endsWith(".png") || imageFile.getName().endsWith(".jpg"))) {

                                // Calea relativă așa cum va fi salvată în BD
                                String relativePath = "stickere/" + categoryName + "/" + imageFile.getName();

                                boolean exists = productService.getAllProduct().stream()
                                        .anyMatch(p -> p.getImageName() != null && p.getImageName().equals(relativePath));

                                if (!exists) {
                                    Product product = new Product();
                                    String simpleName = imageFile.getName().substring(0, imageFile.getName().lastIndexOf('.'));
                                    product.setName("Sticker " + categoryName + " " + simpleName);
                                    product.setCategory(category);
                                    product.setPrice(10.0);
                                    product.setWeight(0.1);
                                    product.setDescription("Template creativ pentru personalizare din categoria " + categoryName);

                                    // Salvăm calea corectă în BD
                                    product.setImageName(relativePath);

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
        // Aducem categoriile FĂRĂ stickere
        model.addAttribute("categories", categoryService.getAllCategoryExcludingStickers());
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

    // --- ȘTERGERE CATEGORIE ---
    @GetMapping("/admin/categories/delete/{id}")
    public String deleteCategory(@PathVariable int id) {
        categoryService.removeCategoryById(id);
        return "redirect:/admin/categories";
    }

    // --- EDITARE CATEGORIE ---
    @GetMapping("/admin/categories/update/{id}")
    public String updateCategoryGet(@PathVariable int id, Model model) {
        Optional<Category> category = categoryService.getCategoryById(id);
        if(category.isPresent()) {
            model.addAttribute("category", category.get());
            // Folosim inteligent același formular minimalist pe care l-am creat deja pentru adăugare!
            return "categoriesAdd";
        }
        return "redirect:/admin/categories";
    }

    // --- SECȚIUNEA PRODUSE FIZICE ---
    @GetMapping("/admin/products")
    public String products(Model model) {
        model.addAttribute("products", productService.getAllProductExcludingStickers());
        return "products";
    }

    // --- SECȚIUNEA STICKERE ---
    @GetMapping("/admin/stickers")
    public String stickers(Model model) {
        model.addAttribute("products", productService.getAllStickers());
        return "stickers";
    }

    // --- RUTA PENTRU BUTONUL ROȘU DE ȘTERGERE ---
    @GetMapping("/admin/stickers/delete-all")
    public String deleteAllStickers() {
        productService.deleteAllStickers();
        return "redirect:/admin/stickers"; // Ne întoarcem pe pagină după ce am șters tot
    }

    // --- ADAUGĂ PRODUS ---
    @GetMapping("/admin/products/add")
    public String productAddGet(Model model) {
        Product product = new Product();
        product.setCategory(new Category());

        model.addAttribute("product", product);
        // Filtrăm și dropdown-ul de categorii ca să nu putem adăuga un produs fizic în categoria de Stickere
        model.addAttribute("categories", categoryService.getAllCategoryExcludingStickers());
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

        if (product.getCategory() != null && product.getCategory().getId() != 0) {
            Category categorieReala = categoryService.getAllCategory().stream()
                    .filter(c -> c.getId() == product.getCategory().getId())
                    .findFirst()
                    .orElse(null);
            if (categorieReala != null) {
                product.setCategory(categorieReala);
            }
        }

        // Asigură-te că folderul 'produse' există fizic pe server
        java.nio.file.Path produsePath = Paths.get(uploadDir, "produse");
        if (!Files.exists(produsePath)) {
            Files.createDirectories(produsePath);
        }

        // Salvare Poza 1
        if (!file.isEmpty()) {
            String imageUUID = file.getOriginalFilename();
            // Salvează fizic în 'produse'
            Files.write(Paths.get(uploadDir, "produse", imageUUID), file.getBytes());
            // Scrie calea corectă în BD
            product.setImageName("produse/" + imageUUID);
        } else {
            product.setImageName(imgName);
        }

        // Salvare Poza 2
        if (file2 != null && !file2.isEmpty()) {
            String imageUUID2 = file2.getOriginalFilename();
            Files.write(Paths.get(uploadDir, "produse", imageUUID2), file2.getBytes());
            product.setImageName2("produse/" + imageUUID2);
        } else {
            product.setImageName2(imgName2.isEmpty() ? null : imgName2);
        }

        // Salvare Poza 3
        if (file3 != null && !file3.isEmpty()) {
            String imageUUID3 = file3.getOriginalFilename();
            Files.write(Paths.get(uploadDir, "produse", imageUUID3), file3.getBytes());
            product.setImageName3("produse/" + imageUUID3);
        } else {
            product.setImageName3(imgName3.isEmpty() ? null : imgName3);
        }

        // Salvare Poza 4
        if (file4 != null && !file4.isEmpty()) {
            String imageUUID4 = file4.getOriginalFilename();
            Files.write(Paths.get(uploadDir, "produse", imageUUID4), file4.getBytes());
            product.setImageName4("produse/" + imageUUID4);
        } else {
            product.setImageName4(imgName4.isEmpty() ? null : imgName4);
        }

        productService.addProduct(product);

        // Verificăm dacă e sticker ca să știm unde redirecționăm
        boolean isSticker = product.getCategory() != null &&
                product.getCategory().getName().equalsIgnoreCase("Stickere");

        return isSticker ? "redirect:/admin/stickers" : "redirect:/admin/products";
    }

    // --- ȘTERGERE INTELIGENTĂ ---
    @GetMapping("/admin/product/delete/{id}")
    public String deleteProduct(@PathVariable long id) {
        Optional<Product> productOpt = productService.getProductById(id);

        if(productOpt.isPresent()) {
            Product p = productOpt.get();
            // Corectare logică Blacklist
            boolean isSticker = p.getCategory() != null &&
                    p.getCategory().getName().equalsIgnoreCase("Stickere");

            productService.removeProductById(id);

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
            // Ascundem stickerele din dropdown și la editare
            model.addAttribute("categories", categoryService.getAllCategoryExcludingStickers());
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

    // --- MARCHEAZĂ COMANDA CA FINALIZATĂ ---
    @GetMapping("/admin/orders/complete/{id}")
    public String completeOrder(@PathVariable Long id) {
        // Căutăm comanda în baza de date
        java.util.Optional<com.licenta.securecommerce.model.Order> orderOptional = orderService.getOrderById(id);

        if (orderOptional.isPresent()) {
            com.licenta.securecommerce.model.Order order = orderOptional.get();
            order.setOrderStatus("Finalizată"); // Schimbăm statusul
            orderService.saveOrder(order);      // O salvăm înapoi în baza de date
        }

        return "redirect:/admin/orders"; // Ne întoarcem pe pagina de comenzi
    }

    // --- ȘTERGE COMANDA ---
    @GetMapping("/admin/orders/delete/{id}")
    public String deleteOrder(@PathVariable Long id) {
        orderService.deleteOrderById(id);
        return "redirect:/admin/orders";
    }

    // --- SECȚIUNEA JURNAL SECURITATE ---
    @GetMapping("/admin/security-logs")
    public String securityLogs(Model model) {
        model.addAttribute("logs", securityLogService.getAllLogs());
        return "securityLogs";
    }


    // SIMULARE ATAC (Aici va interveni WAF-ul tău real și va bloca requestul înainte să ajungă aici)
    @PostMapping("/admin/simulate-attack")
    public String simulateAttack(@RequestParam("payload") String payload,
                                 @RequestParam("attackType") String attackType,
                                 org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {

        // NOTĂ: Dacă filtrul tău de XSS sau SQLi funcționează global,
        // acest request va fi blocat ÎNAINTE să ruleze acest cod.
        // Dacă ajunge aici, înseamnă că payload-ul a trecut (sau filtrul nu e activ pe această rută).

        redirectAttributes.addFlashAttribute("message", "Payload trimis: " + payload);
        redirectAttributes.addFlashAttribute("status", "Atacul a trecut de filtre (Atenție!)");

        return "redirect:/admin/simulator";
    }

    // PAGINĂ DE ALERTĂ WAF DINAMICĂ
    @GetMapping("/alertWaf")
    public String wafAlert(@RequestParam(value = "type", defaultValue = "Activitate Suspectă") String type, Model model) {
        // Trimitem tipul de atac către pagina HTML
        model.addAttribute("attackType", type);
        return "alertWaf";
    }

    // ==========================================
    // SECTIUNEA GESTIONARE UTILIZATORI
    // ==========================================
    @GetMapping("/admin/users")
    public String getUsers(Model model) {
        model.addAttribute("users", userRepository.findAll());
        return "users";
    }

    @GetMapping("/admin/users/delete/{id}")
    public String deleteUser(@PathVariable int id) {
        userRepository.deleteById(id);
        return "redirect:/admin/users";
    }

    @GetMapping("/admin/users/promote/{id}")
    public String promoteUser(@PathVariable int id) {
        com.licenta.securecommerce.model.User user = userRepository.findById(id).orElse(null);
        if (user != null) {
            com.licenta.securecommerce.model.Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElseGet(() -> {
                com.licenta.securecommerce.model.Role r = new com.licenta.securecommerce.model.Role();
                r.setName("ROLE_ADMIN");
                return roleRepository.save(r);
            });
            java.util.List<com.licenta.securecommerce.model.Role> noileRoluri = new java.util.ArrayList<>();
            noileRoluri.add(adminRole);
            user.setRoles(noileRoluri);
            userRepository.save(user);
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/admin/users/demote/{id}")
    public String demoteUser(@PathVariable Integer id) { // (sau Long, cum ai tu definit)
        com.licenta.securecommerce.model.User user = userRepository.findById(id).orElse(null);

        if (user != null) {
            // 1. Îi retragem drepturile de ADMIN
            user.getRoles().removeIf(role -> role.getName().equals("ROLE_ADMIN"));

            // 2. PLASA DE SIGURANȚĂ: Verificăm dacă mai are rolul de CLIENT
            boolean hasUserRole = user.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_USER"));

            // 3. Dacă nu îl are, i-l adăugăm la loc din baza de date
            if (!hasUserRole) {
                List<Role> allRoles = roleRepository.findAll();
                for (com.licenta.securecommerce.model.Role r : allRoles) {
                    if (r.getName().equals("ROLE_USER")) {
                        user.getRoles().add(r);
                        break;
                    }
                }
            }

            // Salvăm utilizatorul "reparat"
            userRepository.save(user);
        }

        return "redirect:/admin/users";
    }

    // ==========================================
    // SECȚIUNEA SETĂRI & INTELIGENȚĂ ARTIFICIALĂ
    // ==========================================
    @GetMapping("/admin/settings")
    public String settings(Model model) {
        com.licenta.securecommerce.model.StoreSettings settings = storeSettingsRepository.findById(1).orElseGet(() -> {
            com.licenta.securecommerce.model.StoreSettings defaultSettings = new com.licenta.securecommerce.model.StoreSettings();
            return storeSettingsRepository.save(defaultSettings);
        });
        model.addAttribute("settings", settings);
        return "settings";
    }

    @PostMapping("/admin/settings/update")
    public String updateSettings(@ModelAttribute("settings") com.licenta.securecommerce.model.StoreSettings updatedSettings) {
        updatedSettings.setId(1);
        storeSettingsRepository.save(updatedSettings);
        return "redirect:/admin?settingsSaved=true";
    }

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
        if (voucherRepository.findByCode(code.toUpperCase()).isEmpty()) {
            com.licenta.securecommerce.model.Voucher v = new com.licenta.securecommerce.model.Voucher();
            v.setCode(code.toUpperCase().trim());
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

    // ==========================================
    // SECȚIUNEA HACKING SIMULATOR (PENTRU LICENȚĂ)
    // ==========================================
    @GetMapping("/admin/simulator")
    public String hackerSimulator() {
        return "simulator";
    }

    @PostMapping("/admin/simulator/attack")
    public String processAttack(@RequestParam("payload") String payload, Model model) {
        model.addAttribute("message", "Payload inofensiv: '" + payload + "'. A trecut de securitate.");
        return "simulator";
    }

    // ==========================================
    // SIMULARE IPS (ANTI-BRUTE FORCE)
    // ==========================================
    @PostMapping("/admin/simulate-bruteforce")
    public String simulateBruteForce(org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        String hackerIp = "185.88.22.104"; // Un IP fictiv de hacker

        // 1. Generăm 5 încercări eșuate rapide (Credential Stuffing)
        for(int i = 1; i <= 5; i++) {
            securityLogService.logAttack("Autentificare Eșuată", hackerIp, "admin@site.ro / parola_furata_" + i, "/login", "LOW");
        }

        // 2. Declanșăm alerta critică de Brute Force la a 6-a încercare
        securityLogService.logAttack("BRUTE FORCE DETECTED", hackerIp, "Activitate tip Bot (Credential Stuffing)", "/login", "CRITICAL");

        // 3. Sistemul IPS banează automat IP-ul!
        if (!blacklistedIPRepository.existsByIpAddress(hackerIp)) {
            com.licenta.securecommerce.model.BlackListedIP ban = new com.licenta.securecommerce.model.BlackListedIP();
            ban.setIpAddress(hackerIp);
            ban.setReason("Auto-Ban IPS: Atac Brute Force / Credential Stuffing");
            blacklistedIPRepository.save(ban);
        }

        redirectAttributes.addFlashAttribute("message", "Atac Brute Force generat. IP-ul " + hackerIp + " a fost blocat automat de IPS, iar logurile au fost populate cu 6 cereri malițioase.");
        redirectAttributes.addFlashAttribute("status", "Simulare IPS Reușită");

        return "redirect:/admin/simulator";
    }
}