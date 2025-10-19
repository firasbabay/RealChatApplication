package com.babay.chatapp.Service;

import com.babay.chatapp.Jwt.JwtService;
import com.babay.chatapp.Model.User;
import com.babay.chatapp.Repository.UserRepository;
import com.babay.chatapp.dto.LoginRequestDto;
import com.babay.chatapp.dto.LoginResponseDto;
import com.babay.chatapp.dto.RegisterRequestDto;
import com.babay.chatapp.dto.UserDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AuthenticationService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtService jwtService;

    public UserDto signup(RegisterRequestDto registerRequestDto){
        if(userRepository.findByUsername(registerRequestDto.getUsername()).isPresent()){
            throw new RuntimeException("username is already in use");
        }
        if (userRepository.findByEmail(registerRequestDto.getEmail()).isPresent()) {
            throw new RuntimeException("Email is already in use");
        }
        User user = new User();
        user.setUsername(registerRequestDto.getUsername());
        user.setEmail(registerRequestDto.getEmail());
        user.setPassword(passwordEncoder.encode(registerRequestDto.getPassword()));

        User saveduser = userRepository.save(user);
        return convertToUserDto(saveduser);
    }

    public LoginResponseDto login(LoginRequestDto loginRequestDto){
        User user = userRepository.findByUsername(loginRequestDto.getUsername())
                .orElseThrow(() -> new RuntimeException("Username not found"));
        if (!passwordEncoder.matches(loginRequestDto.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid credentials");
        }
        userRepository.updateUserOnlineStatus(loginRequestDto.getUsername(), true);
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(loginRequestDto.getUsername(), loginRequestDto.getPassword()));
        String jwtToken = jwtService.generateToken(user);
        return LoginResponseDto.builder()
                .token(jwtToken)
                .userDTO(convertToUserDto(user))
                .build();
    }

    public ResponseEntity<String> logout(Authentication authentication) {
        if (authentication != null) {
            String username = authentication.getName();
            userRepository.updateUserOnlineStatus(username, false);
        }
        ResponseCookie responseCookie = ResponseCookie.from("JWT", "")
                .httpOnly(true)
                .secure(true)
                .path("/")
                .maxAge(0)
                .sameSite("Strict")
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, responseCookie.toString())
                .body("Logged out successfully");
    }

    public Map<String, Boolean> getOnlineUsers() {
        return userRepository.findByIsOnlineTrue()
                .stream()
                .collect(Collectors.toMap(User::getUsername, User::isOnline));
    }
    public UserDto convertToUserDto (User user){
        UserDto userDto = new UserDto();
        userDto.setId(user.getId());
        userDto.setUsername(user.getUsername());
        userDto.setEmail(user.getEmail());

        return userDto;
    }

}
