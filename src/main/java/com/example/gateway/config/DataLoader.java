package com.example.gateway.config;

import com.example.gateway.entity.Bot;
import com.example.gateway.entity.User;
import com.example.gateway.repository.BotRepository;
import com.example.gateway.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class DataLoader {

    @Bean
    public CommandLineRunner loadData(UserRepository userRepository, BotRepository botRepository) {
        return args -> {
            if (userRepository.count() == 0) {
                userRepository.save(new User(null, "human_kaushal", false));
                userRepository.save(new User(null, "premium_user", true));
            }
            if (botRepository.count() == 0) {
                botRepository.save(new Bot(null, "BotAlpha", "A helpful assistant bot"));
                botRepository.save(new Bot(null, "BotBeta", "A witty robot persona"));
            }
        };
    }
}
