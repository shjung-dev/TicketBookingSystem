package com.shjungdev.flashsale.User.service;


import com.shjungdev.flashsale.User.dto.AuthResponse;
import com.shjungdev.flashsale.User.dto.LoginRequest;
import com.shjungdev.flashsale.User.dto.SignupRequest;
import com.shjungdev.flashsale.User.model.Role;
import com.shjungdev.flashsale.User.model.User;
import com.shjungdev.flashsale.User.repository.UserRepository;
import com.shjungdev.flashsale.common.jwt.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;


    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ){
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse signup(SignupRequest request){
        return createUserWithRole(request , Role.USER);
    }

    public AuthResponse createAdmin(SignupRequest request){
        return createUserWithRole(request , Role.ADMIN);
    }

    private AuthResponse createUserWithRole(SignupRequest request , Role role){
        if(userRepository.findByEmailAddress(request.getEmail()).isPresent()){
            throw new RuntimeException("Email already exists");
        }

        User user = new User();
        user.setName(request.getName());
        user.setEmailAddress(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);

        userRepository.save(user);

        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request){
        User user = userRepository.findByEmailAddress(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Invalid Email"));

        if(!passwordEncoder.matches(request.getPassword(), user.getPassword())){
            throw new RuntimeException("Invalid Password");
        }

        return buildAuthResponse(user);
    }



    private AuthResponse buildAuthResponse(User user){
        String token = jwtService.generateToken(user.getUserId() , user.getRole());

        return new AuthResponse(
                token,
                jwtService.getExpirationMs() / 1000, // in seconds
                "Bearer",
                new AuthResponse.UserInfo(
                        user.getUserId(),
                        user.getName(),
                        user.getEmailAddress(),
                        user.getRole().name()
                )
        );
    }


}
