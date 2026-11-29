package com.example.demo.repository;

import com.example.demo.entity.Profile;
import com.example.demo.entity.Role;
import com.example.demo.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveUserWithProfileCascade() {
        User user = new User("Alex", "alex@example.com", Role.STUDENT);
        user.setProfile(new Profile("Java learner", "http://avatar.url/alex.png"));

        User saved = userRepository.save(user);
        assertThat(saved.getId()).isNotNull();

        User found = userRepository.findByEmail("alex@example.com").orElseThrow();
        assertThat(found.getName()).isEqualTo("Alex");
        assertThat(found.getRole()).isEqualTo(Role.STUDENT);
        assertThat(found.getProfile().getBio()).isEqualTo("Java learner");
    }

}