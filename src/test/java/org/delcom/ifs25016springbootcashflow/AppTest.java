package org.delcom.ifs25016springbootcashflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.delcom.ifs25016springbootcashflow.domain.entity.Role;
import org.delcom.ifs25016springbootcashflow.domain.repository.IUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class AppTest {

    @Autowired
    IUserRepository users;

    @Test
    void contextLoadsAndSeedsRootAdmin() throws Exception {
        var admin = users.findByUsername("admin");
        assertTrue(admin.isPresent());
        assertEquals(Role.ADMIN, admin.get().role());
    }
}
