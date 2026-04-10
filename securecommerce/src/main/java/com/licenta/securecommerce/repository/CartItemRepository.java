package com.licenta.securecommerce.repository;

import com.licenta.securecommerce.model.CartItem;
import com.licenta.securecommerce.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    // Ne trebuie o metodă care să aducă doar produsele clientului logat
    List<CartItem> findAllByUser(User user);
}