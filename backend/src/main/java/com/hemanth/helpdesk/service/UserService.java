package com.hemanth.helpdesk.service;

import com.hemanth.helpdesk.dto.RegisterRequest;
import com.hemanth.helpdesk.dto.UserResponse;
import com.hemanth.helpdesk.entity.Role;
import com.hemanth.helpdesk.entity.User;
import com.hemanth.helpdesk.exception.BusinessRuleException;
import com.hemanth.helpdesk.exception.NotFoundException;
import com.hemanth.helpdesk.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Self sign-up is only for customers. Agents and QA reviewers are created by the company. */
    @Transactional
    public UserResponse registerCustomer(RegisterRequest request) {
        String email = request.email().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Email already registered: " + email);
        }
        User user = userRepository.save(new User(request.name(), email, passwordEncoder.encode(request.password()),
                Role.CUSTOMER));
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public UserResponse me(String email) {
        return UserResponse.from(getByEmail(email));
    }

    public User getByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found: " + email));
    }
}
