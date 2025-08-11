package com.rafaSilva27.wordyApp.mapper;

import com.rafaSilva27.wordyApp.dto.UserDto;
import com.rafaSilva27.wordyApp.models.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

public static UserDto toDto (User user){
    if (user == null) return null;

    UserDto userDto = new UserDto();

    userDto.setUsername(user.getUsername());
    userDto.setEmail(user.getEmail());
    userDto.setPassword(user.getPassword());
return userDto;

}

public static User toEntity(UserDto userDto){
    if (userDto == null) return null;

    User user = new User();

    user.setUsername(userDto.getUsername());
    user.setEmail(userDto.getEmail());
    user.setPassword(userDto.getPassword());

return user;
}


}
