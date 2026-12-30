package com.claimit;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.claimit.claim.ClaimRepository;
import com.claimit.claim.ClaimStatus;
import com.claimit.report.FoundReport;
import com.claimit.report.FoundReportRepository;
import com.claimit.report.LostReportRepository;
import com.claimit.user.AppUser;
import com.claimit.user.AppUserRepository;
import com.claimit.user.LoggedInUser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Walks through the pages the way a visitor would. Uses an in-memory database. */
@SpringBootTest
@ActiveProfiles("test")
@Import(TestSetup.class)
class ReportFlowTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private AppUserRepository users;
    @Autowired
    private ClaimRepository claims;
    @Autowired
    private LostReportRepository lostReports;
    @Autowired
    private FoundReportRepository foundReports;

    private MockMvc mvc;
    private LoggedInUser finder;
    private LoggedInUser stranger;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        for (String table : new String[] {"email_links", "problem_reports", "claims", "matches", "item_history",
                "lost_reports", "found_reports", "users"}) {
            jdbc.update("DELETE FROM " + table);
        }
        finder = new LoggedInUser(users.save(new AppUser("Finder", "finder@example.com", null, "{noop}x")), true);
        stranger = new LoggedInUser(users.save(new AppUser("Stranger", "stranger@example.com", null, "{noop}x")), true);
    }

    @Test
    void visitorCanSignUpAndLogIn() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("name", "Asha").param("email", "Asha@Example.com")
                        .param("password", "long enough").param("consent", "true"))
                .andExpect(redirectedUrl("/login?registered"));

        mvc.perform(formLogin("/login").userParameter("email").user("asha@example.com").password("long enough"))
                .andExpect(redirectedUrl("/my-reports"));
    }

    @Test
    void everyPageOpens() throws Exception {
        for (String page : new String[] {"/", "/found-items", "/login", "/register", "/forgot-password", "/new-password",
                "/confirm-email", "/confirm-email/again"}) {
            mvc.perform(get(page)).andExpect(status().isOk());
        }
        for (String page : new String[] {"/lost/new", "/found/new", "/my-reports", "/claims", "/account"}) {
            mvc.perform(get(page).with(user(finder))).andExpect(status().isOk());
        }
    }

    @Test
    void visitorMustLogInToReport() throws Exception {
        mvc.perform(get("/lost/new")).andExpect(status().is3xxRedirection());
    }

    @Test
    void publicPageHidesTheDetailsOfAFoundItem() throws Exception {
        reportFoundBag();

        mvc.perform(get("/found-items"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bag or pouch")))
                .andExpect(content().string(containsString("Udupi bus stand")))
                .andExpect(content().string(not(containsString("spectacles"))))
                .andExpect(content().string(not(containsString("Wildcraft"))))
                .andExpect(content().string(not(containsString("Tea stall"))))
                .andExpect(content().string(not(containsString("13.34"))));
    }

    @Test
    void onlyTheReporterCanSeeThePhotoOrCloseTheReport() throws Exception {
        FoundReport report = reportFoundBag();

        mvc.perform(get("/found/" + report.getId() + "/photo").with(user(finder)))
                .andExpect(status().isOk());
        mvc.perform(get("/found/" + report.getId() + "/photo").with(user(stranger)))
                .andExpect(status().isNotFound());
        mvc.perform(post("/found/" + report.getId() + "/close").with(user(stranger)).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/found/" + report.getId() + "/close").with(user(finder)).with(csrf()))
                .andExpect(redirectedUrl("/my-reports?closed"));
        mvc.perform(get("/found-items"))
                .andExpect(content().string(not(containsString("Udupi bus stand"))));
    }

    @Test
    void lostReportIsSavedAndShownToItsOwner() throws Exception {
        mvc.perform(withItem(multipart("/lost"), "Small cloth bag with keys")
                        .param("searchDistanceKm", "5").with(user(finder)).with(csrf()))
                .andExpect(redirectedUrl("/my-reports?saved"));

        mvc.perform(get("/my-reports").with(user(finder)))
                .andExpect(content().string(containsString("Small cloth bag with keys")));
        mvc.perform(get("/my-reports").with(user(stranger)))
                .andExpect(content().string(not(containsString("Small cloth bag with keys"))));
    }

    @Test
    void aadhaarNumberIsNotSaved() throws Exception {
        mvc.perform(withItem(multipart("/lost"), "Wallet with Aadhaar 1234 5678 9012")
                        .param("searchDistanceKm", "5").with(user(finder)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Please remove Aadhaar")));
        assertEquals(0, lostReports.count());
    }

    @Test
    void lostItemIsMatchedClaimedAndReturned() throws Exception {
        reportFoundBag();
        mvc.perform(withItem(multipart("/lost"), "Small pouch with my glasses")
                        .param("searchDistanceKm", "5").with(user(stranger)).with(csrf()))
                .andExpect(redirectedUrl("/my-reports?saved"));
        long lostId = lostReports.findAll().get(0).getId();
        long foundId = foundReports.findAll().get(0).getId();

        // The owner sees that something similar was found, but none of the details.
        mvc.perform(get("/lost/" + lostId + "/matches").with(user(stranger)))
                .andExpect(content().string(containsString("Looks similar")))
                .andExpect(content().string(not(containsString("Wildcraft"))))
                .andExpect(content().string(not(containsString("Tea stall"))))
                .andExpect(content().string(not(containsString(TestSetup.AI_REASON))));
        mvc.perform(get("/lost/" + lostId + "/matches").with(user(finder))).andExpect(status().isNotFound());

        String claimPage = "/lost/" + lostId + "/claim/" + foundId;
        mvc.perform(get(claimPage).with(user(stranger)))
                .andExpect(content().string(containsString("What is hanging from the zip?")));
        mvc.perform(post(claimPage).param("answer1", "A small bell").with(user(stranger)).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post(claimPage).param("answer1", "A second try").with(user(stranger)).with(csrf()))
                .andExpect(status().isConflict());

        String claim = "/claims/" + claims.findAll().get(0).getId();
        mvc.perform(get(claim + "/photo").with(user(stranger))).andExpect(status().isNotFound());
        mvc.perform(post(claim + "/accept").with(user(stranger)).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(get(claim).with(user(finder)))
                .andExpect(content().string(containsString("A small bell")))
                .andExpect(content().string(containsString(TestSetup.AI_REASON)));

        mvc.perform(post(claim + "/accept").with(user(finder)).with(csrf())).andExpect(redirectedUrl(claim));
        mvc.perform(get(claim + "/photo").with(user(stranger))).andExpect(status().isOk());
        mvc.perform(get(claim).with(user(stranger)))
                .andExpect(content().string(not(containsString("Tea stall"))))
                .andExpect(content().string(not(containsString(TestSetup.AI_REASON))));

        mvc.perform(post(claim + "/confirm").with(user(stranger)).with(csrf())).andExpect(redirectedUrl(claim));
        mvc.perform(get(claim).with(user(stranger))).andExpect(content().string(containsString("Tea stall")));

        mvc.perform(post(claim + "/returned").with(user(stranger)).with(csrf())).andExpect(redirectedUrl(claim));
        mvc.perform(post(claim + "/returned").with(user(finder)).with(csrf())).andExpect(redirectedUrl(claim));
        assertEquals(ClaimStatus.RETURNED, claims.findAll().get(0).getStatus());
    }

    @Test
    void deletedAccountLeavesNothingPersonalAndIsLoggedOut() throws Exception {
        reportFoundBag();
        mvc.perform(post("/account/delete").param("password", "wrong").with(user(finder)).with(csrf()))
                .andExpect(redirectedUrl("/account?wrongPassword"));
        mvc.perform(post("/account/delete").param("password", "x").with(user(finder)).with(csrf()))
                .andExpect(redirectedUrl("/login?deleted"));

        FoundReport report = foundReports.findAll().get(0);
        assertEquals(FoundReport.REMOVED, report.getDescription());
        assertNull(report.getPhoto());
        assertNull(report.getPlaceNote());
        assertTrue(users.findByEmail("finder@example.com").isEmpty());
        mvc.perform(get("/my-reports").with(user(finder))).andExpect(redirectedUrl("/login?ended"));
    }

    @Test
    void fiveWrongPasswordsMeanWaiting() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(formLogin("/login").userParameter("email").user("finder@example.com").password("wrong"))
                    .andExpect(redirectedUrl("/login?error"));
        }
        mvc.perform(formLogin("/login").userParameter("email").user("finder@example.com").password("x"))
                .andExpect(redirectedUrl("/login?wait"));
    }

    @Test
    void forgottenPasswordNeverSaysWhetherAnAccountExists() throws Exception {
        for (String email : new String[] {"finder@example.com", "nobody@example.com"}) {
            mvc.perform(post("/forgot-password").param("email", email).with(csrf()))
                    .andExpect(redirectedUrl("/login?checkEmail"));
        }
        mvc.perform(post("/new-password").param("secret", "guess").param("password", "long enough").with(csrf()))
                .andExpect(redirectedUrl("/forgot-password?expired"));
    }

    private FoundReport reportFoundBag() throws Exception {
        ByteArrayOutputStream picture = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(50, 50, BufferedImage.TYPE_INT_RGB), "png", picture);

        mvc.perform(withItem(multipart("/found")
                        .file(new MockMultipartFile("photo", "bag.png", "image/png", picture.toByteArray())),
                        "Cloth pouch with spectacles inside")
                        .param("brand", "Wildcraft")
                        .param("returnWay", "SAFE_PLACE")
                        .param("placeNote", "Tea stall beside the stand")
                        .param("question1", "What is hanging from the zip?")
                        .with(user(finder)).with(csrf()))
                .andExpect(redirectedUrl("/my-reports?saved"));
        return foundReports.findAll().get(0);
    }

    private static MockMultipartHttpServletRequestBuilder withItem(MockMultipartHttpServletRequestBuilder request, String description) {
        return request
                .param("category", "BAG")
                .param("colour", "BLUE")
                .param("description", description)
                .param("itemDate", LocalDate.now().toString())
                .param("areaName", "Udupi bus stand")
                .param("latitude", "13.3409")
                .param("longitude", "74.7421");
    }
}
