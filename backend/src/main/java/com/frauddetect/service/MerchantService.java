package com.frauddetect.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.frauddetect.model.MerchantProfile;
import com.frauddetect.repository.MerchantRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Service
public class MerchantService {

    private static final Logger log = LoggerFactory.getLogger(MerchantService.class);
    private static final String CACHE_PREFIX = "merchant:";
    private static final Duration CACHE_TTL = Duration.ofHours(1);

    private final MerchantRepository merchantRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    public MerchantService(MerchantRepository merchantRepository,
                           RedisTemplate<String, String> redisTemplate,
                           ObjectMapper objectMapper) {
        this.merchantRepository = merchantRepository;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public Optional<MerchantProfile> getMerchantProfile(String merchantId) {
        String cacheKey = CACHE_PREFIX + merchantId;

        // Try cache first
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                MerchantProfile profile = objectMapper.readValue(cached, MerchantProfile.class);
                log.debug("Cache hit for merchant={} key={}", merchantId, cacheKey);
                return Optional.of(profile);
            }
            log.debug("Cache miss for merchant={} key={}", merchantId, cacheKey);
        } catch (Exception e) {
            log.debug("Cache error for merchant={}: {}", merchantId, e.getMessage());
        }

        // Query database
        Optional<MerchantProfile> profile = merchantRepository.findByMerchantId(merchantId);

        // Cache result
        profile.ifPresent(p -> {
            try {
                String json = objectMapper.writeValueAsString(p);
                redisTemplate.opsForValue().set(cacheKey, json, CACHE_TTL);
                log.debug("Cached merchant={} key={} ttl={}", merchantId, cacheKey, CACHE_TTL);
            } catch (JsonProcessingException e) {
                log.warn("Failed to serialize merchant for cache: {}", merchantId, e);
            } catch (Exception e) {
                log.warn("Failed to cache merchant={}: {}", merchantId, e.getMessage());
            }
        });

        return profile;
    }
}
