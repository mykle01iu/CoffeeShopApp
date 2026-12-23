package com.coffeeshop.backend;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.dto.RegisterRequest;
import com.coffeeshop.backend.entity.Post;
import com.coffeeshop.backend.entity.Role;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.PostRepository;
import com.coffeeshop.backend.repository.UserRepository;
import com.coffeeshop.backend.security.JwtService;
import com.coffeeshop.backend.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Stage9ContentNotificationIntegrationTest {
    private static final String TEST_JWT_KEY="MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWYwMTIzNDU2Nzg5YWJjZGVm";
    @DynamicPropertySource static void properties(DynamicPropertyRegistry r){r.add("jwt.secret",()->TEST_JWT_KEY);}
    @Autowired MockMvc mvc;
    @Autowired PostRepository posts;
    @Autowired UserRepository users;
    @Autowired AuthService authService;
    @Autowired JwtService jwtService;

    @BeforeEach void clean(){
        posts.deleteAll();
        users.findByEmail("stage9-user@example.test").ifPresent(users::delete);
        users.findByEmail("stage9-admin@example.test").ifPresent(users::delete);
    }

    private RegisterRequest register(String name,String email,String phone,String password){
        RegisterRequest r=new RegisterRequest();r.setName(name);r.setEmail(email);r.setPhone(phone);r.setPassword(password);return r;
    }

    @Test void unpublishedPostIsNotPublic() throws Exception{
        Post p=new Post();p.setSlug("draft");p.setTitle("Draft");p.setContent("Draft content");p.setType("NEWS");p.setAvailable(true);p.setPublishedAt(VietnamTime.now().plusDays(1));posts.save(p);
        mvc.perform(get("/api/posts/draft")).andExpect(status().isNotFound());
    }

    @Test void homeReturnsRequiredStructure() throws Exception{
        mvc.perform(get("/api/home")).andExpect(status().isOk())
                .andExpect(jsonPath("$.banners").exists())
                .andExpect(jsonPath("$.categories").exists()).andExpect(jsonPath("$.newProducts").exists())
                .andExpect(jsonPath("$.bestSellers").exists()).andExpect(jsonPath("$.topSellingProducts").exists())
                .andExpect(jsonPath("$.recommendations").exists()).andExpect(jsonPath("$.featuredProducts").exists())
                .andExpect(jsonPath("$.promotions").exists()).andExpect(jsonPath("$.events").exists()).andExpect(jsonPath("$.news").exists());
    }

    @Test void userCannotAccessAdminContent() throws Exception{
        User u=authService.register(register("Stage9 User","stage9-user@example.test","0912345678","Stage9Password123"));
        mvc.perform(get("/api/admin/banners").header("Authorization","Bearer "+jwtService.generateToken(u)))
                .andExpect(status().isForbidden());
    }

    @Test void adminCanCreateBanner() throws Exception{
        User u=authService.register(register("Stage9 Admin","stage9-admin@example.test","0912345679","Stage9Password123"));
        u.setRole(Role.ADMIN);u=users.save(u);
        mvc.perform(post("/api/admin/banners").header("Authorization","Bearer "+jwtService.generateToken(u))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Banner\",\"imageUrl\":\"https://example.test/banner.png\",\"linkType\":\"POST\",\"linkTarget\":\"stage9\",\"sortOrder\":1,\"available\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Banner"));
    }
}
