package com.tonybro.taskmanagement.service;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import com.tonybro.taskmanagement.dto.UserDTO;
import com.tonybro.taskmanagement.entity.User;
import com.tonybro.taskmanagement.exception.EmailAlreadyInUseException;
import com.tonybro.taskmanagement.exception.InvalidPasswordException;
import com.tonybro.taskmanagement.exception.UserNotFoundException;
import com.tonybro.taskmanagement.repository.UserRepository;
import com.tonybro.taskmanagement.util.UserMapper;

@Service
public class UserService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    UserService(UserRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public UserDTO.Response getUser(Long id) {
        return UserMapper.toUserResponse(findUserOrThrow(id));
    }

    @Transactional
    public UserDTO.Response createUser(UserDTO.CreateUser request) {

        User newUser = UserMapper.toUserEntity(request);
        newUser.setHashedPassword(passwordEncoder.encode(request.password()));
        return UserMapper.toUserResponse(repository.save(newUser));
    }

    @Transactional
    public UserDTO.Response updateUser(Long id, UserDTO.UpdateUser request) {
        User user = findUserOrThrow(id);
        repository.findByEmail(request.email())
                .filter(existingUser -> !existingUser.getUser_id().equals(user.getUser_id()))
                .ifPresent(existingUser -> {
                    throw new EmailAlreadyInUseException("E-mail is already in use");
                });

        user.setName(request.name());
        user.setEmail(request.email());
        return UserMapper.toUserResponse(repository.save(user));
    }

    @Transactional
    public void updatePassword(Long id, UserDTO.UpdatePassword request) {
        User user = findUserOrThrow(id);
        if (!passwordEncoder.matches(request.oldPassword(), user.getHashedPassword())) {
            throw new InvalidPasswordException("Old password is incorrect");
        }
        user.setHashedPassword(passwordEncoder.encode(request.newPassword()));
        repository.save(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        repository.delete(findUserOrThrow(id));
    }

    private User findUserOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new UserNotFoundException("User not found with id:" + id));
    }
}
