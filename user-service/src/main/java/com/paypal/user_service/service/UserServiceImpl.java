package com.paypal.user_service.service;

import com.paypal.user_service.client.WalletClient;
import com.paypal.user_service.dto.CreateWalletRequest;
import com.paypal.user_service.entity.User;
import com.paypal.user_service.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
@Service
public class UserServiceImpl implements UserService {

    private UserRepository userRepository;
    private final WalletClient walletClient;


    public UserServiceImpl(UserRepository userRepository, WalletClient walletClient) {
        this.userRepository = userRepository;
        this.walletClient = walletClient;
        System.out.println("UserServiceImpl created, walletClient = " + walletClient);
    }

    @Override
    public User createUser(User user) {
        User savedUser = userRepository.save(user);
        System.out.println("user saves");
        System.out.println("wallet creatio starts");
        try {
            CreateWalletRequest request = new CreateWalletRequest();
            request.setUserId(savedUser.getId());
            request.setCurrency("INR");
            walletClient.createWallet(request);
            System.out.println("Wallet created: " + request);
        } catch (Exception ex) {
            userRepository.deleteById(savedUser.getId()); // rollback
            throw new RuntimeException("Wallet creation failed, user rolled back", ex);
        }
        System.out.println("wallet creation end" );
        return savedUser;
    }

    @Override
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }


    @Override
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
}
