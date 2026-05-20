package com.licenta.securecommerce.global;

import com.licenta.securecommerce.model.Product;

import java.util.ArrayList;
import java.util.List;

public class GlobalData {
    public static List<Product> cart;

    public static List<Product> favorites;

    static {
        cart = new ArrayList<>();
        favorites = new ArrayList<>();
    }
}