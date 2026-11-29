package com.neurosync.kinemo.iam;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neurosync.kinemo.iam.domain.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import java.util.UUID;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:iam;DB_CLOSE_DELAY=-1", "spring.jpa.hibernate.ddl-auto=create-drop",
    "iam.jwt.secret=kinemo-test-signing-secret-with-at-least-32-bytes"})
@AutoConfigureMockMvc @ActiveProfiles("local")
class IamIntegrationTest {
    @Autowired MockMvc mvc; @Autowired ObjectMapper json; @Autowired UserRepository users;
    static final String PASSWORD = "Prueba-IAM-2026!";
    record Account(String id, String email, String token) {}
    String unique() { return UUID.randomUUID() + "@example.test"; }
    Account account(String role) throws Exception {
        String email = unique();
        var body = json.writeValueAsString(java.util.Map.of("email",email,"password",PASSWORD,"role",role,"firstName","Persona","lastName","Prueba"));
        var registered = mvc.perform(post("/api/v1/users").contentType("application/json").content(body))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.password").doesNotExist()).andExpect(jsonPath("$.passwordHash").doesNotExist())
            .andReturn().getResponse();
        var signed = mvc.perform(post("/api/v1/tokens").contentType("application/json")
            .content(json.writeValueAsString(java.util.Map.of("email",email,"password",PASSWORD))))
            .andExpect(status().isOk()).andReturn().getResponse();
        return new Account(json.readTree(registered.getContentAsString()).path("id").asText(), email,
            "Bearer " + json.readTree(signed.getContentAsString()).path("token").asText());
    }
    String child(Account owner) throws Exception {
        var result = mvc.perform(post("/api/v1/children").header("Authorization",owner.token()).contentType("application/json")
            .content("{\"firstName\":\"Niño\",\"lastName\":\"Prueba\",\"birthDate\":\"2018-04-14\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.parentId").value(Long.valueOf(owner.id()))).andReturn().getResponse();
        return json.readTree(result.getContentAsString()).path("id").asText();
    }
    @Test void openApiGroupsResourcesAndHidesTheLegacyHistoryRoute() throws Exception {
        var response = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var paths = json.readTree(response).path("paths");
        assertTrue(paths.has("/api/v1/crisis-alerts/bracelet-events"));
        assertFalse(paths.has("/api/v1/crisis-alerts/bracelet-history"));
        assertFalse(paths.has("/api/v1/local-demo/session"));
        assertEquals("Users", paths.path("/api/v1/users").path("post").path("tags").get(0).asText());
        assertEquals("Tokens", paths.path("/api/v1/tokens").path("post").path("tags").get(0).asText());
        assertEquals("Episodes", paths.path("/api/v1/children/{childId}/episodes").path("get").path("tags").get(0).asText());
        assertEquals("Episodes", paths.path("/api/v1/children/{childId}/episodes/export").path("get").path("tags").get(0).asText());
        var operations = java.util.Set.of("get", "post", "put", "patch", "delete");
        paths.fields().forEachRemaining(entry -> {
            assertFalse(entry.getKey().contains("history"), entry.getKey());
            entry.getValue().fields().forEachRemaining(operation -> {
                if (operations.contains(operation.getKey())) {
                    operation.getValue().path("tags").forEach(tag ->
                            assertFalse(tag.asText().endsWith("-controller"), tag.asText()));
                }
            });
        });
    }

    @Test void registrationHashesPasswordsNormalizesEmailAndRejectsDuplicatesAndInvalidRoles() throws Exception {
        var account = account("PARENT");
        var stored = users.findByEmail(account.email()).orElseThrow();
        assertNotEquals(PASSWORD,stored.getPasswordHash()); assertTrue(stored.getPasswordHash().startsWith("$2"));
        mvc.perform(post("/api/v1/users").contentType("application/json").content(json.writeValueAsString(java.util.Map.of(
            "email", account.email().toUpperCase(), "password",PASSWORD,"role","PARENT","firstName","Otra","lastName","Persona"))))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/users").contentType("application/json").content(json.writeValueAsString(java.util.Map.of(
            "email",unique(),"password",PASSWORD,"role","ADMIN","firstName","Otra","lastName","Persona"))))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/tokens").contentType("application/json").content(json.writeValueAsString(java.util.Map.of(
            "email",account.email(),"password","incorrecta-123")))).andExpect(status().isUnauthorized());
    }
    @Test void jwtIsRequiredAndLogoutRevokesTheSession() throws Exception {
        var account = account("PARENT");
        mvc.perform(get("/api/v1/users/me").header("Authorization",account.token())).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(account.id()));
        mvc.perform(get("/api/v1/children").with(httpBasic("7001","demo123"))).andExpect(status().isUnauthorized());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("Kinemo API"))
            .andExpect(jsonPath("$.info.license.name").value("MIT"))
            .andExpect(jsonPath("$.servers[0].url").value("/"))
            .andExpect(jsonPath("$.paths['/health'].get.security").isEmpty())
            .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
            .andExpect(jsonPath("$.paths['/api/v1/users'].post.security").isEmpty())
            .andExpect(jsonPath("$.paths['/api/v1/tokens'].post.security").isEmpty());
        mvc.perform(get("/api/v1/users/me").header("Authorization",account.token()+"tampered")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/v1/tokens/current").header("Authorization",account.token())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/users/me").header("Authorization",account.token())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/local-demo/session").header("Authorization",account("PARENT").token())).andExpect(status().isForbidden());
    }
    @Test void newAccountsHaveNoPatientsAndCannotCreateChildrenForAnotherAccount() throws Exception {
        var owner = account("PARENT"); var stranger = account("PARENT"); var professional = account("PSYCHOLOGIST");
        mvc.perform(get("/api/v1/children/accessible").header("Authorization",owner.token())).andExpect(status().isOk()).andExpect(content().json("[]"));
        String child = child(owner);
        mvc.perform(get("/api/v1/children/"+child).header("Authorization",stranger.token())).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/children").header("Authorization",professional.token()).contentType("application/json")
            .content("{\"firstName\":\"Otro\",\"lastName\":\"Niño\",\"birthDate\":\"2018-04-14\"}"))
            .andExpect(status().isForbidden());
    }
    @Test void profileEditsPersistWithoutChangingRoleEmailOrAnotherAccount() throws Exception {
        var account=account("CAREGIVER");var other=account("PARENT");
        mvc.perform(put("/api/v1/users/me").header("Authorization",account.token()).contentType("application/json")
            .content("{\"firstName\":\" Nombre nuevo \",\"lastName\":\"Apellido\",\"phone\":\"987654321\",\"role\":\"PARENT\",\"email\":\"other@example.test\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("Nombre nuevo"))
            .andExpect(jsonPath("$.role").value("CAREGIVER")).andExpect(jsonPath("$.email").value(account.email()));
        mvc.perform(get("/api/v1/users/me").header("Authorization",account.token())).andExpect(status().isOk()).andExpect(jsonPath("$.phone").value("987654321"));
        mvc.perform(get("/api/v1/users/me").header("Authorization",other.token())).andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("Persona"));
        mvc.perform(put("/api/v1/users/me").header("Authorization",account.token()).contentType("application/json").content("{\"firstName\":\" \",\"lastName\":\"Apellido\"}")).andExpect(status().isBadRequest());
    }
    @Test void rejectsAnExpiredTokenEvenIfItsSignatureIsValid() throws Exception {
        var account = account("PARENT");
        var key = io.jsonwebtoken.security.Keys.hmacShaKeyFor("kinemo-test-signing-secret-with-at-least-32-bytes".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var claims = io.jsonwebtoken.Jwts.parser().verifyWith(key).build().parseSignedClaims(account.token().substring(7)).getPayload();
        var expired = io.jsonwebtoken.Jwts.builder().issuer("kinemo").subject(account.id()).id(claims.getId())
            .issuedAt(java.util.Date.from(Instant.now().minusSeconds(120))).expiration(java.util.Date.from(Instant.now().minusSeconds(60)))
            .signWith(key, io.jsonwebtoken.Jwts.SIG.HS256).compact();
        mvc.perform(get("/api/v1/users/me").header("Authorization","Bearer "+expired)).andExpect(status().isUnauthorized());
    }
    @Test void invitationsAndProfessionalAuthorizationConnectRealAccountsAcrossContextsAndRevokeAccess() throws Exception {
        var owner = account("PARENT"); var caregiver = account("CAREGIVER"); var professional = account("PSYCHOLOGIST"); var stranger = account("CAREGIVER");
        String child = child(owner), root = "/api/v1/children/"+child;
        var invited = mvc.perform(post(root+"/care-network/invitations").header("Authorization",owner.token()).contentType("application/json")
            .content(json.writeValueAsString(java.util.Map.of("email",caregiver.email(),"permissions",java.util.List.of("canReadChildProfile")))))
            .andExpect(status().isCreated()).andReturn().getResponse();
        String invitation = json.readTree(invited.getContentAsString()).path("invitations").get(0).path("id").asText();
        mvc.perform(get("/api/v1/care-invitations").header("Authorization",caregiver.token())).andExpect(status().isOk()).andExpect(jsonPath("$[0].childId").value(Long.valueOf(child)));
        mvc.perform(post(root+"/care-network/invitations/"+invitation+"/accept").header("Authorization",stranger.token())).andExpect(status().isForbidden());
        mvc.perform(post(root+"/care-network/invitations/"+invitation+"/accept").header("Authorization",caregiver.token())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/children/accessible").header("Authorization",caregiver.token())).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(Long.valueOf(child)));
        mvc.perform(post(root+"/professionals").header("Authorization",owner.token()).contentType("application/json")
            .content(json.writeValueAsString(java.util.Map.of("email",professional.email())))).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/children/accessible").header("Authorization",professional.token())).andExpect(status().isOk()).andExpect(jsonPath("$[0].firstName").value("Niño"));
        mvc.perform(get("/api/v1/patients").header("Authorization",professional.token())).andExpect(status().isOk()).andExpect(jsonPath("$[0].childId").value(child));
        var registered = mvc.perform(post(root+"/episodes").header("Authorization",caregiver.token()).contentType("application/json")
            .content("{\"description\":\"Cambio de actividad\",\"occurredAt\":\""+Instant.now().minusSeconds(60)+"\",\"crisisSeverity\":\"mild\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse();
        String episode = json.readTree(registered.getContentAsString()).path("id").asText();
        mvc.perform(put(root+"/episodes/"+episode+"/review").header("Authorization",professional.token())).andExpect(status().isOk());
        mvc.perform(get(root+"/episodes").header("Authorization",stranger.token())).andExpect(status().isForbidden());
        mvc.perform(delete(root+"/professionals/"+professional.id()).header("Authorization",owner.token())).andExpect(status().isNoContent());
        mvc.perform(get(root+"/episodes").header("Authorization",professional.token())).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/routines").param("childId",child).header("Authorization",professional.token())).andExpect(status().isForbidden());
        mvc.perform(options("/api/v1/tokens").header("Origin","https://other.example").header("Access-Control-Request-Method","POST"))
            .andExpect(status().isForbidden());
    }
}
