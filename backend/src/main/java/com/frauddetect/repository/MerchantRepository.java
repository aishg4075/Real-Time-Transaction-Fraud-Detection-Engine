package com.frauddetect.repository;

import com.frauddetect.model.MerchantProfile;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface MerchantRepository extends CrudRepository<MerchantProfile, UUID> {

    Optional<MerchantProfile> findByMerchantId(String merchantId);
}
