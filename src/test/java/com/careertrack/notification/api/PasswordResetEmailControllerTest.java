package com.careertrack.notification.api;

import com.careertrack.notification.mail.EmailDeliveryException;
import com.careertrack.notification.mail.PasswordResetEmailSender;
import com.careertrack.notification.security.InternalApiKeyFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PasswordResetEmailController.class,
        properties = "careertrack.internal.api-key=test-only-internal-api-key-32-chars-minimum")
@Import(InternalApiKeyFilter.class)
class PasswordResetEmailControllerTest {

    private static final String PATH = "/internal/notifications/password-reset";
    private static final String SECRET = "test-only-internal-api-key-32-chars-minimum";
    private static final String BODY = """
            {"recipientEmail":"user@example.test","recipientName":"Career User",
            "resetUrl":"https://app.example.test/reset-password#token=highly-sensitive-token",
            "expiresInMinutes":30}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PasswordResetEmailSender emailSender;

    @Test
    void forwardsAuthenticatedRequestToSender() throws Exception {
        mvc.perform(post(PATH).header("X-Internal-Api-Key", SECRET)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNoContent());

        verify(emailSender).sendPasswordResetEmail("user@example.test", "Career User",
                "https://app.example.test/reset-password#token=highly-sensitive-token", 30);
    }

    @Test
    void rejectsMissingApiKey() throws Exception {
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(emailSender);
    }

    @Test
    void rejectsExpiryOutsideFiveToOneHundredTwentyMinutes() throws Exception {
        for (String minutes : new String[]{"4", "121"}) {
            String body = BODY.replace("\"expiresInMinutes\":30", "\"expiresInMinutes\":" + minutes);
            mvc.perform(post(PATH).header("X-Internal-Api-Key", SECRET)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
        verifyNoInteractions(emailSender);
    }

    @Test
    void rejectsInvalidEmail() throws Exception {
        String body = BODY.replace("user@example.test", "not-an-email");
        mvc.perform(post(PATH).header("X-Internal-Api-Key", SECRET)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(emailSender);
    }

    @Test
    void rejectedLinkGivesGenericErrorWithoutToken() throws Exception {
        doThrow(new IllegalArgumentException("Invalid link"))
                .when(emailSender).sendPasswordResetEmail(anyString(), anyString(), anyString(), anyLong());

        mvc.perform(post(PATH).header("X-Internal-Api-Key", SECRET)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(content().string(not(containsString("highly-sensitive-token"))));
    }

    @Test
    void smtpFailureGives503WithoutToken() throws Exception {
        doThrow(new EmailDeliveryException())
                .when(emailSender).sendPasswordResetEmail(anyString(), anyString(), anyString(), anyLong());

        mvc.perform(post(PATH).header("X-Internal-Api-Key", SECRET)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("EMAIL_DELIVERY_FAILED"))
                .andExpect(content().string(not(containsString("highly-sensitive-token"))));
    }
}
