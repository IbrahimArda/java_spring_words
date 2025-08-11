package com.rafaSilva27.wordyApp.controller;

import com.rafaSilva27.wordyApp.dto.UserDto;
import com.rafaSilva27.wordyApp.dto.UserResponseDto;
import com.rafaSilva27.wordyApp.exceptions.UserNotFoundException;
import com.rafaSilva27.wordyApp.mapper.UserMapper;
import com.rafaSilva27.wordyApp.models.User;
import com.rafaSilva27.wordyApp.repository.UserRepository;
import com.rafaSilva27.wordyApp.response.ApiResponse;
import com.rafaSilva27.wordyApp.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
public class UserController {

private final UserService userService;

private final UserRepository userRepository;


    public UserController(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse> getUserById(@PathVariable Long userId){
        User user = userService.getUserById(userId);
        UserDto userDto = UserMapper.toDto(user);

        return ResponseEntity.ok(new ApiResponse("User found!", userDto));
    }


    @GetMapping("/username/{username}")
    public ResponseEntity<ApiResponse> getUserByUsername(@PathVariable String username){
        User user = userService.getUserByUsername(username);
        UserDto userDto = UserMapper.toDto(user);
        return ResponseEntity.ok(new ApiResponse("user found", userDto));
    }

    @PostMapping("/create")
    public ResponseEntity<ApiResponse> createUser( @Valid @RequestBody UserDto userDto){
        UserDto userDto1 = userService.createUser(userDto);
        return ResponseEntity.ok(new ApiResponse("User created!", userDto1));
    }

}
