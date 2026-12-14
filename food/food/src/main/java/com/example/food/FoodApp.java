package com.example.food;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import java.util.*;

@SpringBootApplication
public class FoodApp {
    // Usage: java -jar food.jar menu    -> Menu service   (port 8081)
    //        java -jar food.jar orders  -> Order service  (port 8082)
    public static void main(String[] args) {
        String role = args.length > 0 ? args[0] : "orders";
        SpringApplication app = new SpringApplication(FoodApp.class);
        app.setAdditionalProfiles(role);
        app.setDefaultProperties(Map.of(
                "server.port", role.equals("menu") ? "8081" : "8082",
                "menu.url", "http://localhost:8081"));
        app.run(args);
    }
}

// ---------- Restaurant team: owns menu data ----------
@RestController
@Profile("menu")
class MenuController {
    private final Map<String, Double> menuPrices =
            new HashMap<>(Map.of("pizza", 120.0, "burger", 90.0));

    @GetMapping("/menu/price")
    public Double price(@RequestParam String item) {
        return menuPrices.get(item);
    }
}

// ---------- Orders team: owns order data, asks Menu over HTTP ----------
@RestController
@Profile("orders")
class OrderController {
    private final List<String> orders = new ArrayList<>();
    private final RestTemplate http = new RestTemplate();
    private final String menuUrl;

    OrderController(@Value("${menu.url}") String menuUrl) {
        this.menuUrl = menuUrl;
    }

    @PostMapping("/orders")
    public String order(@RequestParam String customer, @RequestParam String item) {
        Double price = http.getForObject(menuUrl + "/menu/price?item={item}", Double.class, item);
        if (price == null) return "Error: not on the menu";
        orders.add(customer + ":" + item);
        return "Order for " + item + " costs " + price + " EGP";
    }
}