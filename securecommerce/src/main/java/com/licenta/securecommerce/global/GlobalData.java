package com.licenta.securecommerce.global;

import com.licenta.securecommerce.model.Product;

import java.util.ArrayList;
import java.util.List;

// Această clasă ține coșul în memorie pe durata rulării aplicației
public class GlobalData {
    // Lista statică ce reprezintă coșul de cumpărături
    public static List<Product> cart;

    // Bloc static de inițializare
    static {
        cart = new ArrayList<>();
    }
}