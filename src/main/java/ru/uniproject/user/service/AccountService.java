package ru.uniproject.user.service;

import java.util.Locale;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import ru.uniproject.user.entity.User;
import ru.uniproject.user.repository.UserRepository;

@Service
public class AccountService implements UserDetailsService {

    private final UserRepository users;

    public AccountService(UserRepository users) {
        this.users = users;
    }

    private User findAccount(String email) {
        String address = email.strip().toLowerCase(Locale.ROOT);

        return users.findByEmail(address)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Вход недоступен"));
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        User account = findAccount(email);

        return org.springframework.security.core.userdetails.User
                .withUsername(account.getEmail())
                .password(account.getPasswordHash())
                .authorities(account.getRole().getCode())
                .build();
    }

    public String getFullName(String email) {
        return findAccount(email).getFullName();
    }
}