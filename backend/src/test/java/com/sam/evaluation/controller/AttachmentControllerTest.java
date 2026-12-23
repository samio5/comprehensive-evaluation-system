package com.sam.evaluation.controller;

import com.sam.evaluation.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Uploading, downloading and deleting proof files. Files are written to a temporary folder.
 */
class AttachmentControllerTest extends ApiTestSupport {

    private static final byte[] PDF = "%PDF-1.4\n% test certificate\n".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 0};
    private static final byte[] EXE = {'M', 'Z', (byte) 0x90, 0, 3, 0, 0, 0};

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long createDraft(String username) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("categoryId", 2);
        body.put("ruleId", 1);
        body.put("title", "Library volunteer " + username);
        body.put("claimedPoints", 3);
        String response = postAs(username, "/api/applications", body)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private ResultActions upload(String username, long applicationId, String name, String type, byte[] bytes)
            throws Exception {
        return mockMvc.perform(multipart("/api/applications/" + applicationId + "/attachments")
                .file(new MockMultipartFile("file", name, type, bytes))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(username)));
    }

    private long uploadPdf(String username, long applicationId) throws Exception {
        String response = upload(username, applicationId, "certificate.pdf", "application/pdf", PDF)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    @Test
    void uploadPdf() throws Exception {
        long id = createDraft("student");
        upload("student", id, "certificate.pdf", "application/pdf", PDF)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.originalName").value("certificate.pdf"))
                .andExpect(jsonPath("$.data.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.data.storedPath").doesNotExist());

        getAs("student", "/api/applications/" + id).andExpect(jsonPath("$.data.attachments", hasSize(1)));
    }

    @Test
    void uploadPngWithWrongClientTypeUsesRealType() throws Exception {
        long id = createDraft("student");
        upload("student", id, "photo.PNG", "application/octet-stream", PNG)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contentType").value("image/png"));
    }

    @Test
    void fakePdfIsRejected() throws Exception {
        long id = createDraft("student");
        upload("student", id, "certificate.pdf", "application/pdf", EXE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("content")));
    }

    @Test
    void wrongExtensionIsRejected() throws Exception {
        long id = createDraft("student");
        upload("student", id, "tool.exe", "application/octet-stream", EXE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("PDF, JPG and PNG")));
    }

    @Test
    void emptyFileIsRejected() throws Exception {
        long id = createDraft("student");
        upload("student", id, "empty.pdf", "application/pdf", new byte[0])
                .andExpect(status().isBadRequest());
    }

    @Test
    void sixthFileIsRejected() throws Exception {
        long id = createDraft("student");
        for (int i = 0; i < 5; i++) {
            uploadPdf("student", id);
        }
        upload("student", id, "certificate.pdf", "application/pdf", PDF)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("5")));
    }

    @Test
    void uploadToPendingApplicationReturns409() throws Exception {
        upload("student", 1, "certificate.pdf", "application/pdf", PDF)
                .andExpect(status().isConflict());
    }

    @Test
    void uploadToOthersApplicationReturns403() throws Exception {
        long id = createDraft("student");
        upload("stu2", id, "certificate.pdf", "application/pdf", PDF)
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerDownloadsFile() throws Exception {
        long id = createDraft("student");
        long fileId = uploadPdf("student", id);
        getAs("student", "/api/attachments/" + fileId)
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("certificate.pdf")))
                .andExpect(content().bytes(PDF));
    }

    @Test
    void studentCannotDownloadOthersFile() throws Exception {
        long id = createDraft("student");
        long fileId = uploadPdf("student", id);
        getAs("stu2", "/api/attachments/" + fileId).andExpect(status().isForbidden());
    }

    @Test
    void repDownloadsOwnClassFile() throws Exception {
        long id = createDraft("student");
        long fileId = uploadPdf("student", id);
        getAs("rep", "/api/attachments/" + fileId).andExpect(status().isForbidden());
        postAs("student", "/api/applications/" + id + "/submit", Map.of()).andExpect(status().isOk());
        getAs("rep", "/api/attachments/" + fileId).andExpect(status().isOk());
    }

    @Test
    void deleteAttachment() throws Exception {
        long id = createDraft("student");
        long fileId = uploadPdf("student", id);
        deleteAs("student", "/api/attachments/" + fileId).andExpect(status().isOk());
        getAs("student", "/api/attachments/" + fileId).andExpect(status().isNotFound());
    }

    @Test
    void cannotDeleteFileOfSubmittedApplication() throws Exception {
        long id = createDraft("student");
        long fileId = uploadPdf("student", id);
        jdbcTemplate.update("UPDATE bonus_application SET status = 'PENDING_REP' WHERE id = ?", id);
        deleteAs("student", "/api/attachments/" + fileId).andExpect(status().isConflict());
    }
}
