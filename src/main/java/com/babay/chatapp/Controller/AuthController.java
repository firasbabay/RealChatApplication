package com.babay.chatapp.Controller;

import com.babay.chatapp.Model.User;
import com.babay.chatapp.Repository.UserRepository;
import com.babay.chatapp.Service.AuthenticationService;
import com.babay.chatapp.dto.LoginRequestDto;
import com.babay.chatapp.dto.LoginResponseDto;
import com.babay.chatapp.dto.RegisterRequestDto;
import com.babay.chatapp.dto.UserDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private UserRepository userRepository;

    @PostMapping("/signup")
    public ResponseEntity<UserDto> signup(@RequestBody RegisterRequestDto registerRequestDto){
        return ResponseEntity.ok(authenticationService.signup(registerRequestDto));
    }

    @PostMapping("/login")
    public ResponseEntity<UserDto> login(@RequestBody LoginRequestDto loginRequestDto){
        LoginResponseDto loginResponseDto = authenticationService.login(loginRequestDto);
        ResponseCookie responseCookie = ResponseCookie.from("JWT", loginResponseDto.getToken())
                .httpOnly(true)
                .secure(true)
                .path("/")
                .maxAge(1*60*60) //1 hour
                .sameSite("Strict")
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, responseCookie.toString())
                .body(loginResponseDto.getUserDTO());
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logout(Authentication authentication){
        return authenticationService.logout(authentication);
    }

    @GetMapping("/getcurrentuser")
    public ResponseEntity<?> getCurrentUser(Authentication authentication){
        if (authentication == null){
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User Not Authorized");
        }
        String username = authentication.getName();
        User user = userRepository.findByUsername(username).orElseThrow(()->new RuntimeException("User not found"));

        return ResponseEntity.ok(convertToUserDto(user));
    }

    @GetMapping("/online-users")
    public ResponseEntity<Map<String, Boolean>> getOnlineUsers() {
        return ResponseEntity.ok(authenticationService.getOnlineUsers());
    }

    public UserDto convertToUserDto (User user){
        UserDto userDto = new UserDto();
        userDto.setId(user.getId());
        userDto.setUsername(user.getUsername());
        userDto.setEmail(user.getEmail());

        return userDto;
    }
}
