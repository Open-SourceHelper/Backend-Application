package com.neurosync.kinemo.crisisalert.interfaces.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:bc03-iam-workflow;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "iam.jwt.secret=local-test-only-bc03-signing-key-with-at-least-32-bytes"
})
@AutoConfigureMockMvc @ActiveProfiles("local") @Transactional
class IamCrisisWorkflowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    private static final String ROOT = "/api/v1/crisis-alerts";
    record Account(String id, String email, String auth) {}
    Account register(String role) throws Exception {
        var email = "bc03-" + UUID.randomUUID() + "@example.test";
        var password = UUID.randomUUID() + "!";
        var registered = mvc.perform(post("/api/v1/users").contentType("application/json")
                .content(json.writeValueAsString(Map.of("email", email, "password", password,
                        "role", role, "firstName", "Persona", "lastName", "Verificación"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        var signed = mvc.perform(post("/api/v1/tokens").contentType("application/json")
                .content(json.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return new Account(json.readTree(registered).path("id").asText(), email,
                "Bearer " + json.readTree(signed).path("token").asText());
    }
    String child(Account family) throws Exception {
        var response = mvc.perform(post("/api/v1/children").header("Authorization", family.auth())
                .contentType("application/json")
                .content("{\"firstName\":\"Mateo\",\"lastName\":\"Verificación\",\"birthDate\":\"2018-04-14\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(response).path("id").asText();
    }
    void link(Account family, Account professional, String child) throws Exception {
        mvc.perform(post("/api/v1/children/" + child + "/professionals").header("Authorization", family.auth())
                .contentType("application/json").content(json.writeValueAsString(Map.of("email", professional.email()))))
                .andExpect(status().isNoContent());
    }
    String activate(Account family, String child) throws Exception {
        var body = mvc.perform(post(ROOT + "/simulated-bracelet-events").header("Authorization", family.auth())
                .contentType("application/json").content(json.writeValueAsString(Map.of("childId", child))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("alert").path("id").asText();
    }
    @Test void realIamAccountsCanRecordHistoryReviewAnAutomaticAlertAndKeepTheCrisisOpen() throws Exception {
        var family = register("PARENT"); var psychologist = register("PSYCHOLOGIST");
        var child = child(family); link(family, psychologist, child);
        var event = json.writeValueAsString(Map.of("eventId", UUID.randomUUID(), "childId", child, "type", "SIMULATION_STOPPED"));
        mvc.perform(post(ROOT + "/bracelet-history").header("Authorization", family.auth())
                .contentType("application/json").content(event)).andExpect(status().isOk())
                .andExpect(jsonPath("$.actorId").value(family.id()));
        var id = activate(family, child);
        mvc.perform(get(ROOT + "/professional-notifications").header("Authorization", psychologist.auth()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get(ROOT + "/bracelet-history").param("childId", child).header("Authorization", psychologist.auth()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].type").value("SIMULATION_STOPPED"));
        mvc.perform(post(ROOT + "/professional-notifications/" + id + "/review").header("Authorization", psychologist.auth()))
                .andExpect(status().isOk());
        mvc.perform(get(ROOT + "/professional-notifications").header("Authorization", psychologist.auth()))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(get(ROOT + "/" + id).header("Authorization", family.auth()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(get(ROOT).param("childId", child).header("Authorization", psychologist.auth()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get(ROOT + "/" + id).header("Authorization", psychologist.auth()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(patch(ROOT + "/" + id + "/attend").header("Authorization", psychologist.auth()))
                .andExpect(status().isForbidden());
        mvc.perform(post(ROOT).header("Authorization", family.auth()).contentType("application/json")
                .content(json.writeValueAsString(Map.of("childId", child)))).andExpect(status().isConflict());
    }
    @Test void unrelatedAccountsRevokedProfessionalsAndLoggedOutTokensCannotAccessTheAlert() throws Exception {
        var family = register("PARENT"); var psychologist = register("PSYCHOLOGIST"); var stranger = register("PARENT");
        var child = child(family); link(family, psychologist, child); var id = activate(family, child);
        mvc.perform(get(ROOT + "/" + id).header("Authorization", stranger.auth())).andExpect(status().isNotFound());
        mvc.perform(get(ROOT + "/bracelet-history").param("childId", child).header("Authorization", stranger.auth()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/children/" + child + "/professionals/" + psychologist.id())
                .header("Authorization", family.auth())).andExpect(status().isNoContent());
        mvc.perform(get(ROOT + "/professional-notifications").header("Authorization", psychologist.auth()))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(post(ROOT + "/professional-notifications/" + id + "/review").header("Authorization", psychologist.auth()))
                .andExpect(status().isNotFound());
        mvc.perform(get(ROOT).param("childId", child).header("Authorization", psychologist.auth()))
                .andExpect(status().isForbidden());
        mvc.perform(get(ROOT + "/" + id).header("Authorization", psychologist.auth()))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/tokens/current").header("Authorization", family.auth())).andExpect(status().isNoContent());
        mvc.perform(get(ROOT + "/" + id).header("Authorization", family.auth())).andExpect(status().isUnauthorized());
    }
}
