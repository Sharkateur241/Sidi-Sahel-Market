package com.example.mallwebuser.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import javax.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.mallwebuser.service.SahelMarketPortalClient;
import com.example.mallwebuser.util.SessionKeys;
import com.fasterxml.jackson.databind.JsonNode;

@Controller
public class WebController {

    private static final String PLACEHOLDER_IMAGE = "/brand/product-placeholder.svg";

    private final SahelMarketPortalClient client;

    public WebController(SahelMarketPortalClient client) {
        this.client = client;
    }

    @GetMapping({"/", "/home"})
    public String home(Model model, HttpSession session) {
        model.addAttribute("pageTitle", "SAHEL MARKET | Discover quality products");
        model.addAttribute("loggedInUser", safeUserInfo(session));
        model.addAttribute("featuredProducts", loadProductList("/home/recommendProductList", 1, 8, session));
        model.addAttribute("newProducts", loadProductList("/home/newProductList", 1, 8, session));
        model.addAttribute("hotProducts", loadProductList("/home/hotProductList", 1, 8, session));
        model.addAttribute("portalBaseUrl", client.getBaseUrl());
        return "home";
    }

    @GetMapping("/login")
    public String loginPage(Model model) {
        model.addAttribute("pageTitle", "SAHEL MARKET | Sign in");
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
        try {
            JsonNode root = client.postForm("/sso/login", mapOf("username", username, "password", password), null);
            if (root.path("code").asInt() == 200) {
                JsonNode data = root.path("data");
                String token = data.path("tokenHead").asText("Bearer ") + data.path("token").asText();
                session.setAttribute(SessionKeys.TOKEN, token);
                JsonNode infoRoot = client.get("/sso/info", null, token);
                session.setAttribute(SessionKeys.USER_INFO, client.asMap(infoRoot.path("data")));
                redirectAttributes.addFlashAttribute("successMessage", "Welcome back to SAHEL MARKET.");
                return "redirect:/home";
            }
            redirectAttributes.addFlashAttribute("errorMessage", root.path("message").asText("Login failed."));
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "Login failed. Check that sahelmarket-portal is running on port 8085.");
        }
        return "redirect:/login";
    }

    @PostMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes redirectAttributes) {
        session.invalidate();
        redirectAttributes.addFlashAttribute("successMessage", "You are now signed out.");
        return "redirect:/home";
    }

    @GetMapping("/products")
    public String products(@RequestParam(defaultValue = "") String keyword,
                           @RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "12") Integer pageSize,
                           Model model,
                           HttpSession session) {
        List<Map<String, Object>> products = loadProductsSearch(keyword, pageNum, pageSize, session);
        model.addAttribute("pageTitle", "SAHEL MARKET | Shop products");
        model.addAttribute("products", products);
        model.addAttribute("keyword", keyword);
        model.addAttribute("pageNum", pageNum);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("loggedInUser", safeUserInfo(session));
        return "products";
    }

    @GetMapping("/product/{id}")
    public String productDetail(@PathVariable Long id, Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        Map<String, Object> product = loadProductDetail(id, session);
        if (product.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Unable to load product details.");
            return "redirect:/products";
        }
        model.addAttribute("pageTitle", "SAHEL MARKET | " + String.valueOf(product.getOrDefault("name", "Product detail")));
        model.addAttribute("product", product);
        model.addAttribute("displayPrice", usd(resolveProductPrice(product)));
        model.addAttribute("productGallery", resolveGallery(product));
        model.addAttribute("loggedInUser", safeUserInfo(session));
        return "product-detail";
    }

    @PostMapping("/cart/add")
    public String addCart(@RequestParam Long productId,
                          @RequestParam(defaultValue = "1") Integer quantity,
                          RedirectAttributes redirectAttributes,
                          HttpSession session) {
        if (requireLogin(session, redirectAttributes)) {
            return "redirect:/login";
        }
        Map<String, Object> body = new HashMap<>();
        body.put("productId", productId);
        body.put("quantity", quantity);
        JsonNode root = client.postJson("/cart/add", body, auth(session));
        if (root.path("code").asInt() == 200) {
            redirectAttributes.addFlashAttribute("successMessage", "Product added to cart.");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", root.path("message").asText("Failed to add product to cart."));
        }
        return "redirect:/cart";
    }

    @GetMapping("/cart")
    public String cart(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        if (requireLogin(session, redirectAttributes)) {
            return "redirect:/login";
        }
        JsonNode root = client.get("/cart/list", null, auth(session));
        List<Map<String, Object>> items = client.asList(root.path("data"));
        List<Map<String, Object>> prepared = items.stream().map(this::decorateCartItem).collect(Collectors.toList());
        BigDecimal total = prepared.stream().map(this::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("pageTitle", "SAHEL MARKET | Your cart");
        model.addAttribute("cartItems", prepared);
        model.addAttribute("cartTotal", usd(total));
        model.addAttribute("loggedInUser", safeUserInfo(session));
        return "cart";
    }

    @PostMapping("/cart/delete")
    public String deleteCart(@RequestParam Long ids, RedirectAttributes redirectAttributes, HttpSession session) {
        if (requireLogin(session, redirectAttributes)) {
            return "redirect:/login";
        }
        client.postJson("/cart/delete?ids=" + ids, Collections.emptyMap(), auth(session));
        redirectAttributes.addFlashAttribute("successMessage", "Item removed from cart.");
        return "redirect:/cart";
    }

    @GetMapping("/profile")
    public String profile(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        if (requireLogin(session, redirectAttributes)) {
            return "redirect:/login";
        }
        model.addAttribute("pageTitle", "SAHEL MARKET | Profile");
        model.addAttribute("userInfo", safeUserInfo(session));
        model.addAttribute("loggedInUser", safeUserInfo(session));
        return "profile";
    }

    @GetMapping("/orders")
    public String orders(@RequestParam(defaultValue = "1") Integer pageNum,
                         @RequestParam(defaultValue = "5") Integer pageSize,
                         Model model,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        if (requireLogin(session, redirectAttributes)) {
            return "redirect:/login";
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pageNum", pageNum);
        params.put("pageSize", pageSize);
        JsonNode root = client.get("/order/list", params, auth(session));
        Map<String, Object> data = client.asMap(root.path("data"));
        List<Map<String, Object>> orders = listFrom(data.get("list")).stream().map(this::decorateOrder).collect(Collectors.toList());
        model.addAttribute("pageTitle", "SAHEL MARKET | Orders");
        model.addAttribute("orders", orders);
        model.addAttribute("loggedInUser", safeUserInfo(session));
        return "orders";
    }

    private List<Map<String, Object>> loadProductsSearch(String keyword, int pageNum, int pageSize, HttpSession session) {
        try {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("pageNum", pageNum);
            params.put("pageSize", pageSize);
            if (keyword != null && !keyword.trim().isEmpty()) {
                params.put("keyword", keyword.trim());
            }
            JsonNode root = client.get("/product/search", params, auth(session));
            Map<String, Object> data = client.asMap(root.path("data"));
            List<Map<String, Object>> items = listFrom(data.get("list"));
            if (items.isEmpty()) {
                items = loadProductList("/home/recommendProductList", 1, 12, session);
            }
            return items;
        } catch (Exception ex) {
            return demoProducts();
        }
    }

    private Map<String, Object> loadProductDetail(Long id, HttpSession session) {
        try {
            JsonNode root = client.get("/product/detail/" + id, null, auth(session));
            return decorateProduct(client.asMap(root.path("data")));
        } catch (Exception ex) {
            return Collections.emptyMap();
        }
    }

    private List<Map<String, Object>> loadProductList(String path, int pageNum, int pageSize, HttpSession session) {
        try {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("pageNum", pageNum);
            params.put("pageSize", pageSize);
            JsonNode root = client.get(path, params, auth(session));
            JsonNode dataNode = root.path("data");
            List<Map<String, Object>> products;
            if (dataNode.isArray()) {
                products = client.asList(dataNode);
            } else {
                Map<String, Object> data = client.asMap(dataNode);
                products = listFrom(data.get("list"));
            }
            if (products.isEmpty()) {
                return demoProducts();
            }
            return products.stream().map(this::decorateProduct).collect(Collectors.toList());
        } catch (Exception ex) {
            return demoProducts();
        }
    }

    private Map<String, Object> decorateProduct(Map<String, Object> product) {
        Map<String, Object> copy = new LinkedHashMap<>(product);
        copy.put("displayPrice", usd(resolveProductPrice(copy)));
        copy.put("primaryImage", resolvePrimaryImage(copy));
        copy.put("gallery", resolveGallery(copy));
        return copy;
    }

    private Map<String, Object> decorateCartItem(Map<String, Object> item) {
        Map<String, Object> copy = new LinkedHashMap<>(item);
        copy.put("displayPrice", usd(item.get("price")));
        copy.put("displayLineTotal", usd(lineTotal(copy)));
        copy.put("primaryImage", resolvePrimaryImage(copy));
        return copy;
    }

    private Map<String, Object> decorateOrder(Map<String, Object> order) {
        Map<String, Object> copy = new LinkedHashMap<>(order);
        copy.put("displayAmount", usd(firstNonNull(copy.get("payAmount"), copy.get("totalAmount"), copy.get("freightAmount"), 0)));
        copy.put("displayStatus", resolveOrderStatus(copy.get("status")));
        return copy;
    }

    private String auth(HttpSession session) {
        Object token = session.getAttribute(SessionKeys.TOKEN);
        return token == null ? null : token.toString();
    }

    private boolean requireLogin(HttpSession session, RedirectAttributes redirectAttributes) {
        if (session.getAttribute(SessionKeys.TOKEN) == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please sign in first.");
            return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> safeUserInfo(HttpSession session) {
        Object value = session.getAttribute(SessionKeys.USER_INFO);
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        return Collections.emptyMap();
    }

    private Map<String, String> mapOf(String key1, String value1, String key2, String value2) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put(key1, value1);
        map.put(key2, value2);
        return map;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> listFrom(Object value) {
        if (value instanceof List) {
            return ((List<?>) value).stream()
                    .filter(Map.class::isInstance)
                    .map(item -> (Map<String, Object>) item)
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    private BigDecimal lineTotal(Map<String, Object> item) {
        BigDecimal price = parseDecimal(item.get("price"));
        BigDecimal quantity = parseDecimal(item.get("quantity"));
        return price.multiply(quantity);
    }

    private Object resolveProductPrice(Map<String, Object> product) {
        Object price = product.get("price");
        if (price != null) {
            return price;
        }
        Object skuStockList = product.get("skuStockList");
        if (skuStockList instanceof List && !((List<?>) skuStockList).isEmpty() && ((List<?>) skuStockList).get(0) instanceof Map) {
            return ((Map<?, ?>) ((List<?>) skuStockList).get(0)).get("price");
        }
        return BigDecimal.ZERO;
    }

    private List<String> resolveGallery(Map<String, Object> product) {
        List<String> images = new ArrayList<>();
        Object pic = firstNonNull(product.get("pic"), product.get("productPic"), product.get("albumPic"), product.get("coverPic"));
        if (pic != null) {
            images.add(normalizeImageUrl(String.valueOf(pic)));
        }
        Object albumPics = product.get("albumPics");
        if (albumPics instanceof String) {
            Arrays.stream(String.valueOf(albumPics).split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(this::normalizeImageUrl)
                    .forEach(images::add);
        }
        if (images.isEmpty()) {
            images.add(PLACEHOLDER_IMAGE);
        }
        return images.stream().distinct().collect(Collectors.toList());
    }

    private String resolvePrimaryImage(Map<String, Object> product) {
        return resolveGallery(product).get(0);
    }

    private String normalizeImageUrl(String image) {
        if (image == null || image.trim().isEmpty()) {
            return PLACEHOLDER_IMAGE;
        }
        String trimmed = image.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("/")) {
            return trimmed;
        }
        return client.getBaseUrl().replaceAll("/$", "") + "/" + trimmed.replaceAll("^/+", "");
    }

    private String usd(Object value) {
        BigDecimal amount = parseDecimal(value).setScale(2, RoundingMode.HALF_UP);
        NumberFormat format = NumberFormat.getCurrencyInstance(Locale.US);
        return format.format(amount);
    }

    private BigDecimal parseDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private String resolveOrderStatus(Object status) {
        int code;
        try {
            code = Integer.parseInt(String.valueOf(status));
        } catch (Exception ex) {
            return "Unknown";
        }
        switch (code) {
            case 0: return "Pending payment";
            case 1: return "Pending shipment";
            case 2: return "Shipped";
            case 3: return "Completed";
            case 4: return "Closed";
            case 5: return "Invalid";
            default: return "Unknown";
        }
    }

    private Object firstNonNull(Object... values) {
        for (Object value : values) {
            if (value != null && !(value instanceof String && ((String) value).trim().isEmpty())) {
                return value;
            }
        }
        return null;
    }

    private List<Map<String, Object>> demoProducts() {
        List<Map<String, Object>> demo = new ArrayList<>();
        demo.add(demoProduct(1001L, "Premium Wireless Headphones", "Deep bass, long battery and clean SAHEL MARKET style.", "129.00", "/brand/demo-headphones.svg"));
        demo.add(demoProduct(1002L, "Smart Fitness Watch", "Track steps, heart rate and everyday performance.", "89.00", "/brand/demo-watch.svg"));
        demo.add(demoProduct(1003L, "Portable Bluetooth Speaker", "Compact speaker with powerful sound for daily use.", "59.00", "/brand/demo-speaker.svg"));
        demo.add(demoProduct(1004L, "Professional Backpack", "Sleek travel bag for work, school and business trips.", "74.00", "/brand/demo-backpack.svg"));
        return demo;
    }

    private Map<String, Object> demoProduct(Long id, String name, String subTitle, String price, String image) {
        Map<String, Object> product = new LinkedHashMap<>();
        product.put("id", id);
        product.put("name", name);
        product.put("subTitle", subTitle);
        product.put("description", subTitle);
        product.put("price", price);
        product.put("pic", image);
        product.put("stock", 18);
        return decorateProduct(product);
    }
}
