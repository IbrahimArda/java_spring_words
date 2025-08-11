package com.rafaSilva27.wordyApp.service;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

@Component
public class WordValidatorService {

    private Set<String> validWords = new HashSet<>();

    @PostConstruct
    public void loadWordsFromFile() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/turkce_kelime_listesi.txt"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                validWords.add(line.trim().toUpperCase());
            }
            System.out.println("✅ Kelimeler yüklendi. Toplam: " + validWords.size());
        } catch (Exception e) {
            System.err.println("❌ Kelimeler yüklenemedi: " + e.getMessage());
        }
    }

    public boolean isValid(String word) {
        return validWords.contains(word.toUpperCase());
    }
}