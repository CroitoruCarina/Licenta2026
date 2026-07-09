package com.licenta.securecommerce.controller;

import com.licenta.securecommerce.filter.SecurityInterceptor;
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

    public static String uploadDir = System.getProperty("user.dir") + "/src/main/resources/static/productImages";

    @Autowired
    CategoryService categoryService;

    @Autowired
    ProductService productService;

    @Autowired
    OrderService orderService;

    @Autowired
    private SecurityInterceptor securityInterceptor;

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

    @Autowired
    com.licenta.securecommerce.service.ImageSecurityService imageSecurityService;

    @GetMapping("/admin")
    public String adminHome(Model model) {
        model.addAttribute("totalUsers", userRepository.count());
        model.addAttribute("totalAlerts", securityLogService.getAllLogs().size());

        java.util.List<com.licenta.securecommerce.model.Order> comenzi = orderService.getAllOrders();
        model.addAttribute("totalOrders", comenzi.size());

        double totalRevenue = comenzi.stream().mapToDouble(com.licenta.securecommerce.model.Order::getTotalAmount).sum();
        model.addAttribute("totalRevenue", totalRevenue);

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

        java.util.List<com.licenta.securecommerce.model.SecurityLog> allLogs = securityLogService.getAllLogs();

        java.util.Map<String, Long> attackCounts = allLogs.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        com.licenta.securecommerce.model.SecurityLog::getAttackType,
                        java.util.stream.Collectors.counting()
                ));

        java.util.List<String> securityLabels = new java.util.ArrayList<>(attackCounts.keySet());
        java.util.List<Long> securityData = new java.util.ArrayList<>(attackCounts.values());

        if(securityLabels.isEmpty()) {
            securityLabels.add("Sistem Curat (0 Atacuri)");
            securityData.add(1L);
        }

        model.addAttribute("securityLabels", securityLabels);
        model.addAttribute("securityData", securityData);

        return "adminHome";
    }

    @GetMapping("/admin/categories")
    public String getCat(Model model) {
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

    @GetMapping("/admin/categories/delete/{id}")
    public String deleteCategory(@PathVariable int id) {
        categoryService.removeCategoryById(id);
        return "redirect:/admin/categories";
    }

    @GetMapping("/admin/categories/update/{id}")
    public String updateCategoryGet(@PathVariable int id, Model model) {
        Optional<Category> category = categoryService.getCategoryById(id);
        if(category.isPresent()) {
            model.addAttribute("category", category.get());
            return "categoriesAdd";
        }
        return "redirect:/admin/categories";
    }

    @GetMapping("/admin/products")
    public String products(Model model) {
        model.addAttribute("products", productService.getAllProductExcludingStickers());
        return "products";
    }

    @GetMapping("/admin/products/add")
    public String productAddGet(Model model) {
        Product product = new Product();
        product.setCategory(new Category());

        model.addAttribute("product", product);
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

        java.nio.file.Path produsePath = Paths.get(uploadDir, "produse");
        if (!Files.exists(produsePath)) {
            Files.createDirectories(produsePath);
        }

        if (!file.isEmpty()) {
            String imageUUID = file.getOriginalFilename();
            byte[] sanitizedBytes = imageSecurityService
                    .sanitizeImage(file.getBytes());
            Files.write(Paths.get(uploadDir, "produse", imageUUID),
                    sanitizedBytes);
            product.setImageName("produse/" + imageUUID);
        } else {
            product.setImageName(imgName);
        }

        if (file2 != null && !file2.isEmpty()) {
            String imageUUID2 = file2.getOriginalFilename();
            byte[] sanitizedBytes2 = imageSecurityService
                    .sanitizeImage(file2.getBytes());
            Files.write(Paths.get(uploadDir, "produse", imageUUID2),
                    sanitizedBytes2);
            product.setImageName2("produse/" + imageUUID2);
        } else {
            product.setImageName2(imgName2.isEmpty() ? null : imgName2);
        }

        productService.addProduct(product);

        boolean isSticker = product.getCategory() != null &&
                product.getCategory().getName().equalsIgnoreCase("Stickere");

        return isSticker ? "redirect:/admin/stickers" : "redirect:/admin/products";
    }

    @GetMapping("/admin/product/delete/{id}")
    public String deleteProduct(@PathVariable long id) {
        Optional<Product> productOpt = productService.getProductById(id);

        if(productOpt.isPresent()) {
            Product p = productOpt.get();
            boolean isSticker = p.getCategory() != null &&
                    p.getCategory().getName().equalsIgnoreCase("Stickere");

            productService.removeProductById(id);

            if(isSticker) {
                return "redirect:/admin/stickers";
            }
        }
        return "redirect:/admin/products";
    }

    @GetMapping("/admin/product/update/{id}")
    public String updateProductGet(@PathVariable long id, Model model) {
        Optional<Product> productOpt = productService.getProductById(id);
        if(productOpt.isPresent()) {
            model.addAttribute("product", productOpt.get());
            model.addAttribute("categories", categoryService.getAllCategoryExcludingStickers());
            return "productsAdd";
        }
        return "redirect:/admin/products";
    }

    @GetMapping("/admin/import-stickere")
    public String importStickereDinFoldere() {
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

    @GetMapping("/admin/stickers")
    public String stickers(Model model) {
        model.addAttribute("products", productService.getAllStickers());
        return "stickers";
    }

    @GetMapping("/admin/stickers/delete-all")
    public String deleteAllStickers() {
        productService.deleteAllStickers();
        return "redirect:/admin/stickers";
    }


    @GetMapping("/admin/orders")
    public String viewOrders(Model model) {
        model.addAttribute("orders", orderService.getAllOrders());
        return "orders";
    }

    @GetMapping("/admin/orders/complete/{id}")
    public String completeOrder(@PathVariable Long id) {
        java.util.Optional<com.licenta.securecommerce.model.Order> orderOptional = orderService.getOrderById(id);

        if (orderOptional.isPresent()) {
            com.licenta.securecommerce.model.Order order = orderOptional.get();
            order.setOrderStatus("Finalizată");
            orderService.saveOrder(order);
        }

        return "redirect:/admin/orders";
    }

    @GetMapping("/admin/orders/delete/{id}")
    public String deleteOrder(@PathVariable Long id) {
        orderService.deleteOrderById(id);
        return "redirect:/admin/orders";
    }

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
    public String demoteUser(@PathVariable Integer id) {
        com.licenta.securecommerce.model.User user = userRepository.findById(id).orElse(null);

        if (user != null) {
            user.getRoles().removeIf(role -> role.getName().equals("ROLE_ADMIN"));

            boolean hasUserRole = user.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_USER"));

            if (!hasUserRole) {
                List<Role> allRoles = roleRepository.findAll();
                for (com.licenta.securecommerce.model.Role r : allRoles) {
                    if (r.getName().equals("ROLE_USER")) {
                        user.getRoles().add(r);
                        break;
                    }
                }
            }

            userRepository.save(user);
        }

        return "redirect:/admin/users";
    }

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

    @GetMapping("/admin/security-logs")
    public String securityLogs(Model model) {
        model.addAttribute("logs", securityLogService.getAllLogs());
        return "securityLogs";
    }


    @PostMapping("/admin/simulate-attack")
    public String simulateAttack(
            @RequestParam("payload") String payload,
            @RequestParam("attackType") String attackType,
            jakarta.servlet.http.HttpServletRequest request,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {

        String ip = request.getRemoteAddr();

        if (securityInterceptor.containsXss(payload)) {
            securityLogService.logAttack("XSS (Cross-Site Scripting)",
                    ip, payload, "/admin/simulate-attack", "HIGH");
            redirectAttributes.addFlashAttribute("message",
                    "Payload XSS detectat și blocat: " + payload);
            redirectAttributes.addFlashAttribute("status", "BLOCAT DE WAF");
        } else if (securityInterceptor.containsSqli(payload)) {
            securityLogService.logAttack("SQL Injection",
                    ip, payload, "/admin/simulate-attack", "CRITICAL");
            redirectAttributes.addFlashAttribute("message",
                    "Payload SQL Injection detectat și blocat: " + payload);
            redirectAttributes.addFlashAttribute("status", "BLOCAT DE WAF");
        } else {
            redirectAttributes.addFlashAttribute("message",
                    "Payload inofensiv: " + payload);
            redirectAttributes.addFlashAttribute("status",
                    "Payload-ul nu a declanșat filtrele WAF");
        }

        return "redirect:/admin/simulator";
    }

    @GetMapping("/alertWaf")
    public String wafAlert(@RequestParam(value = "type", defaultValue = "Activitate Suspectă") String type, Model model) {
        model.addAttribute("attackType", type);
        return "alertWaf";
    }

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

    @GetMapping("/admin/simulator")
    public String hackerSimulator() {
        return "simulator";
    }

    @PostMapping("/admin/simulator/attack")
    public String processAttack(@RequestParam("payload") String payload, Model model) {
        model.addAttribute("message", "Payload inofensiv: '" + payload + "'. A trecut de securitate.");
        return "simulator";
    }

    @PostMapping("/admin/simulate-bruteforce")
    public String simulateBruteForce(org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        String hackerIp = "185.88.22.104";

        for(int i = 1; i <= 5; i++) {
            securityLogService.logAttack("Autentificare Eșuată", hackerIp, "admin@site.ro / parola_furata_" + i, "/login", "LOW");
        }

        securityLogService.logAttack("BRUTE FORCE DETECTED", hackerIp, "Activitate tip Bot (Credential Stuffing)", "/login", "CRITICAL");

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