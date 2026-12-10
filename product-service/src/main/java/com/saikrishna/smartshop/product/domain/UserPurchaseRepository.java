package com.saikrishna.smartshop.product.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserPurchaseRepository extends JpaRepository<UserPurchase, Long> {

    List<UserPurchase> findByUserIdOrderByPurchasedAtDesc(String userId);
}
