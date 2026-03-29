package com.licenta.securecommerce.repository;

import com.licenta.securecommerce.model.Voucher;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface VoucherRepository extends JpaRepository<Voucher, Long> {
    // Ne va ajuta la Checkout să găsim voucherul introdus de client
    Optional<Voucher> findByCode(String code);
}