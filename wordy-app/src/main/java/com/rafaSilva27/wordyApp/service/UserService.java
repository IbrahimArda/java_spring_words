package com.rafaSilva27.wordyApp.service;

import com.rafaSilva27.wordyApp.dto.UserDto;
import com.rafaSilva27.wordyApp.exceptions.AlreadyExistsException;
import com.rafaSilva27.wordyApp.exceptions.UserNotFoundException;
import com.rafaSilva27.wordyApp.mapper.UserMapper;
import com.rafaSilva27.wordyApp.models.User;
import com.rafaSilva27.wordyApp.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository){
        this.userRepository = userRepository;
    }


    public User getUserById(Long id){

        return userRepository.findById(id)
                .orElseThrow(()-> new UserNotFoundException("user not found!!"));
    }

    public User getUserByUsername(String username){
        return userRepository.findByUsername(username)
                .orElseThrow(()-> new UserNotFoundException("user not found"));
    }

    public UserDto createUser(UserDto userDto) {
        if (userRepository.existsByUsername(userDto.getUsername()) ||
                userRepository.existsByEmail(userDto.getEmail())) {
            throw new AlreadyExistsException("user already exists!!");
        }

        User user = UserMapper.toEntity(userDto);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        User savedUser = userRepository.save(user);

        return UserMapper.toDto(savedUser);
    }





}
