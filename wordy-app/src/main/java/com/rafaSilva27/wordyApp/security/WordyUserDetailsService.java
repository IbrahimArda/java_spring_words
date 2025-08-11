    package com.rafaSilva27.wordyApp.security;

    import com.rafaSilva27.wordyApp.models.User;
    import com.rafaSilva27.wordyApp.repository.UserRepository;
    import org.springframework.security.core.userdetails.UserDetails;
    import org.springframework.security.core.userdetails.UserDetailsService;
    import org.springframework.security.core.userdetails.UsernameNotFoundException;
    import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
    import org.springframework.stereotype.Service;

    import java.util.Optional;

    @Service
    public class WordyUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;


        public WordyUserDetailsService(UserRepository userRepository) {
            this.userRepository = userRepository;

        }

        @Override
        public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new UsernameNotFoundException("user not found!"));


            WordyUserDetails userDetails = new WordyUserDetails();
            userDetails.setId(user.getId());
            userDetails.setUsername(user.getUsername());
            userDetails.setEmail(user.getEmail());
            userDetails.setPassword(user.getPassword());

            return userDetails;
        }
    }
