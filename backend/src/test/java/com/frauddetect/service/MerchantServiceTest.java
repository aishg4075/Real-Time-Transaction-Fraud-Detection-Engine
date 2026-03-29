package com.frauddetect.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.frauddetect.model.MerchantProfile;
import com.frauddetect.repository.MerchantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MerchantServiceTest {

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private MerchantService merchantService;

    private MerchantProfile testProfile;

    @BeforeEach
    void setUp() {
        merchantService = new MerchantService(merchantRepository, redisTemplate, objectMapper);
        testProfile = new MerchantProfile(
                UUID.randomUUID(), "MCH001", "Test Merchant", "electronics",
                "USA", "New York", BigDecimal.valueOf(150.0), 10000L,
                BigDecimal.valueOf(0.05), Instant.now().minus(Duration.ofDays(365)), Instant.now()
        );
    }

    @Test
    @DisplayName("Cache hit returns MerchantProfile from Redis without querying DB")
    void cacheHitReturnsFromRedis() throws Exception {
        String json = objectMapper.writeValueAsString(testProfile);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("merchant:MCH001")).thenReturn(json);

        Optional<MerchantProfile> result = merchantService.getMerchantProfile("MCH001");

        assertTrue(result.isPresent());
        assertEquals("MCH001", result.get().merchantId());
        verify(merchantRepository, never()).findByMerchantId(anyString());
    }

    @Test
    @DisplayName("Cache miss fetches from DB and caches the result")
    void cacheMissFetchesFromDbAndCaches() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("merchant:MCH001")).thenReturn(null);
        when(merchantRepository.findByMerchantId("MCH001")).thenReturn(Optional.of(testProfile));

        Optional<MerchantProfile> result = merchantService.getMerchantProfile("MCH001");

        assertTrue(result.isPresent());
        assertEquals("MCH001", result.get().merchantId());
        verify(merchantRepository).findByMerchantId("MCH001");
        verify(valueOperations).set(eq("merchant:MCH001"), anyString(), any(Duration.class));
    }

    @Test
    @DisplayName("getMerchantProfile with unknown merchant returns empty")
    void getMerchantProfileUnknownMerchantReturnsEmpty() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("merchant:UNKNOWN")).thenReturn(null);
        when(merchantRepository.findByMerchantId("UNKNOWN")).thenReturn(Optional.empty());

        Optional<MerchantProfile> result = merchantService.getMerchantProfile("UNKNOWN");

        assertTrue(result.isEmpty());
        verify(valueOperations, never()).set(eq("merchant:UNKNOWN"), anyString(), any(Duration.class));
    }
}
