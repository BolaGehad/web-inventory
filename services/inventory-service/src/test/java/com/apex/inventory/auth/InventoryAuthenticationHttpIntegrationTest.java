package com.apex.inventory.auth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.apex.inventory.InventoryManagementApplication;
import com.apex.inventory.outbox.OutboxEvent;
import com.apex.inventory.outbox.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Base64;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@SpringBootTest(classes = InventoryManagementApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(InventoryAuthenticationHttpIntegrationTest.ProtectedRouteConfiguration.class)
class InventoryAuthenticationHttpIntegrationTest {
    private static final String DB_USERNAME = "inventory_app";
    private static final String DB_PASSWORD = "inventory-test-password";
    private static final String MANAGER_EMAIL = "manager@example.test";
    private static final String STAFF_EMAIL = "staff@example.test";
    private static final String MANAGER_PASSWORD = "manager-test-password";
    private static final String STAFF_PASSWORD = "staff-test-password";
    private static final String DISABLED_EMAIL = "disabled@example.test";
    private static final String DISABLED_PASSWORD = "disabled-test-password";
    private static final String ADMIN_EMAIL = "admin@example.test";
    private static final String ADMIN_PASSWORD = "admin-test-password";
    private static final String JWT_ISSUER = "https://apex-auth.integration.test";
    private static final String JWT_AUDIENCE = "apex-inventory-api";
    private static final KeyPair JWT_KEY_PAIR = createJwtKeyPair();
    private static final Pattern TOKEN_PATTERN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern UUID_PATTERN = Pattern.compile("\"id\":\"([0-9a-fA-F-]{36})\"");
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("inventory_db")
            .withUsername(DB_USERNAME)
            .withPassword(DB_PASSWORD);

    @LocalServerPort
    private int port;

    @Autowired private JdbcTemplate jdbc;
    @Autowired private OutboxRepository outbox;

    private UUID managerBranchId;
    private UUID staffBranchId;
    private String managerBranchCode;
    private String staffBranchCode;

    @DynamicPropertySource
    static void configureDatabaseAndJwt(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        properties.add("spring.datasource.username", POSTGRES::getUsername);
        properties.add("spring.datasource.password", POSTGRES::getPassword);
        properties.add("apex.jwt.private-key-base64", () -> Base64.getEncoder().encodeToString(
                JWT_KEY_PAIR.getPrivate().getEncoded()));
        properties.add("apex.jwt.public-key-base64", () -> Base64.getEncoder().encodeToString(
                JWT_KEY_PAIR.getPublic().getEncoded()));
        properties.add("apex.jwt.issuer", () -> JWT_ISSUER);
        properties.add("apex.jwt.audience", () -> JWT_AUDIENCE);
        properties.add("apex.jwt.access-token-ttl", () -> "PT15M");
    }

    @BeforeEach
    void addTestUsers() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            addUser(connection, MANAGER_EMAIL, MANAGER_PASSWORD, "Manager", true, "INVENTORY_MANAGER");
            addUser(connection, STAFF_EMAIL, STAFF_PASSWORD, "Staff", true, "INVENTORY_STAFF");
            addUser(connection, DISABLED_EMAIL, DISABLED_PASSWORD, "Disabled", false, "INVENTORY_STAFF");
            addUser(connection, ADMIN_EMAIL, ADMIN_PASSWORD, "Administrator", true, "SYSTEM_ADMINISTRATOR");
            managerBranchCode = "M" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            staffBranchCode = "S" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            managerBranchId = insertBranch(connection, managerBranchCode, "Manager branch " + managerBranchCode);
            staffBranchId = insertBranch(connection, staffBranchCode, "Staff branch " + staffBranchCode);
            assignBranch(connection, MANAGER_EMAIL, managerBranchId);
            assignBranch(connection, STAFF_EMAIL, staffBranchId);
        }
    }

    @Test
    void loginReturnsBearerJwtAndProfileAndTokenAuthorizesByRole() throws Exception {
        HttpResponse<String> response = postLogin(" Manager@Example.Test ", MANAGER_PASSWORD);

        assertEquals(HttpStatus.OK.value(), response.statusCode());
        assertTrue(response.body().contains("\"tokenType\":\"Bearer\""));
        assertTrue(response.body().contains("\"email\":\"" + MANAGER_EMAIL + "\""));
        assertTrue(response.body().contains("INVENTORY_MANAGER"));
        assertFalse(response.headers().firstValue(HttpHeaders.SET_COOKIE).isPresent());

        String token = tokenFrom(response.body());
        HttpResponse<String> authorized = getWithToken("/api/test-auth/manager", token);
        assertEquals(HttpStatus.OK.value(), authorized.statusCode());
        assertEquals("manager access", authorized.body());
    }

    @Test
    void outboxClaimsAreExclusiveAndFailedInvocationsCanBeRetried() {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO outbox_events(id,event_type,aggregate_id,payload) VALUES(?,?,?,?::jsonb)",
                id, "TEST_EVENT", UUID.randomUUID(), "{\"eventId\":\"" + id + "\"}");
        var claimed = outbox.claim(10, java.time.Duration.ofSeconds(30));
        OutboxEvent event = claimed.stream().filter(item -> item.id().equals(id)).findFirst().orElseThrow();
        assertTrue(outbox.claim(10, java.time.Duration.ofSeconds(30)).stream().noneMatch(item -> item.id().equals(id)));

        outbox.markFailed(event, new IllegalStateException("temporary invoke error"));
        assertEquals("PENDING", jdbc.queryForObject("SELECT status FROM outbox_events WHERE id=?", String.class, id));
        assertEquals(1, jdbc.queryForObject("SELECT attempt_count FROM outbox_events WHERE id=?", Integer.class, id));

        jdbc.update("UPDATE outbox_events SET next_attempt_at=CURRENT_TIMESTAMP - INTERVAL '1 second' WHERE id=?", id);
        OutboxEvent retry = outbox.claim(10, java.time.Duration.ofSeconds(30)).stream()
                .filter(item -> item.id().equals(id)).findFirst().orElseThrow();
        outbox.markAccepted(retry);
        assertEquals("DISPATCHED", jdbc.queryForObject("SELECT status FROM outbox_events WHERE id=?", String.class, id));
        assertEquals(2, jdbc.queryForObject("SELECT attempt_count FROM outbox_events WHERE id=?", Integer.class, id));
    }

    @Test
    void exposesOidcDiscoveryAndOnlyThePublicRsaJwk() throws Exception {
        HttpResponse<String> discovery = get("/.well-known/openid-configuration");
        HttpResponse<String> jwks = get("/.well-known/jwks.json");

        assertEquals(HttpStatus.OK.value(), discovery.statusCode());
        assertTrue(discovery.body().contains("\"issuer\":\"" + JWT_ISSUER + "\""));
        assertTrue(discovery.body().contains("\"jwks_uri\":\"" + JWT_ISSUER + "/.well-known/jwks.json\""));
        assertEquals(HttpStatus.OK.value(), jwks.statusCode());
        assertTrue(jwks.body().contains("\"kid\":\"apex-rsa-v1\""));
        assertTrue(jwks.body().contains("\"kty\":\"RSA\""));
        assertFalse(jwks.body().contains("\"d\":"), "JWKS must never publish the private exponent");
    }

    @Test
    void missingOrInvalidBearerTokenCannotReachProtectedRoute() throws Exception {
        HttpResponse<String> missing = get("/api/test-auth/manager");
        HttpResponse<String> invalid = getWithToken("/api/test-auth/manager", "not-a-jwt");

        assertEquals(HttpStatus.UNAUTHORIZED.value(), missing.statusCode());
        assertEquals(HttpStatus.UNAUTHORIZED.value(), invalid.statusCode());
    }

    @Test
    void rejectsTokenWithAnUnexpectedAudience() throws Exception {
        String token = tokenWithAudience("untrusted-api");

        HttpResponse<String> response = getWithToken("/api/test-auth/manager", token);

        assertEquals(HttpStatus.UNAUTHORIZED.value(), response.statusCode());
    }

    @Test
    void staffCannotUseManagerOnlyOperation() throws Exception {
        String token = tokenFrom(postLogin(STAFF_EMAIL, STAFF_PASSWORD).body());

        HttpResponse<String> response = getWithToken("/api/test-auth/manager", token);

        assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode());
    }

    @Test
    void wrongPasswordUnknownUserAndDisabledUserReceiveSameUnauthorizedStatus() throws Exception {
        HttpResponse<String> wrongPassword = postLogin(MANAGER_EMAIL, "wrong-password");
        HttpResponse<String> unknown = postLogin("missing@example.test", "any-password");
        HttpResponse<String> disabled = postLogin(DISABLED_EMAIL, DISABLED_PASSWORD);

        assertEquals(HttpStatus.UNAUTHORIZED.value(), wrongPassword.statusCode());
        assertEquals(HttpStatus.UNAUTHORIZED.value(), unknown.statusCode());
        assertEquals(HttpStatus.UNAUTHORIZED.value(), disabled.statusCode());
        assertFalse(unknown.body().contains("missing@example.test"));
    }

    @Test
    void branchListingAndDetailsAreLimitedToTheAuthenticatedUsersAssignments() throws Exception {
        String managerToken = tokenFrom(postLogin(MANAGER_EMAIL, MANAGER_PASSWORD).body());
        String staffToken = tokenFrom(postLogin(STAFF_EMAIL, STAFF_PASSWORD).body());

        HttpResponse<String> managerBranches = getWithToken("/api/v1/branches", managerToken);
        HttpResponse<String> otherBranch = getWithToken("/api/v1/branches/" + staffBranchId, managerToken);
        HttpResponse<String> staffBranches = getWithToken("/api/v1/branches", staffToken);

        assertEquals(HttpStatus.OK.value(), managerBranches.statusCode());
        assertTrue(managerBranches.body().contains(managerBranchCode));
        assertFalse(managerBranches.body().contains(staffBranchCode));
        assertEquals(HttpStatus.NOT_FOUND.value(), otherBranch.statusCode());
        assertEquals(HttpStatus.OK.value(), staffBranches.statusCode());
        assertTrue(staffBranches.body().contains(staffBranchCode));
        assertFalse(staffBranches.body().contains(managerBranchCode));
    }

    @Test
    void onlySystemAdministratorsCanCreateBranchesOrReplaceUserAssignments() throws Exception {
        String adminToken = tokenFrom(postLogin(ADMIN_EMAIL, ADMIN_PASSWORD).body());
        String managerToken = tokenFrom(postLogin(MANAGER_EMAIL, MANAGER_PASSWORD).body());
        String staffToken = tokenFrom(postLogin(STAFF_EMAIL, STAFF_PASSWORD).body());

        HttpResponse<String> forbiddenCreate = sendJson(
                "POST", "/api/v1/branches", staffToken,
                "{\"code\":\"DENIED\",\"name\":\"Denied branch\"}");
        HttpResponse<String> created = sendJson(
                "POST", "/api/v1/branches", adminToken,
                "{\"code\":\"NEW-" + UUID.randomUUID().toString().substring(0, 8)
                        + "\",\"name\":\"New restaurant\",\"address\":\"Downtown\"}");

        assertEquals(HttpStatus.FORBIDDEN.value(), forbiddenCreate.statusCode());
        assertEquals(HttpStatus.CREATED.value(), created.statusCode());
        Matcher idMatcher = UUID_PATTERN.matcher(created.body());
        assertTrue(idMatcher.find(), "branch creation returns its generated ID");
        UUID createdBranchId = UUID.fromString(idMatcher.group(1));
        UUID staffUserId = UUID.nameUUIDFromBytes(STAFF_EMAIL.getBytes(StandardCharsets.UTF_8));

        HttpResponse<String> managerAssignment = sendJson(
                "PUT", "/api/v1/users/" + staffUserId + "/branches", managerToken,
                "{\"branchIds\":[\"" + createdBranchId + "\"]}");
        HttpResponse<String> assigned = sendJson(
                "PUT", "/api/v1/users/" + staffUserId + "/branches", adminToken,
                "{\"branchIds\":[\"" + createdBranchId + "\"]}");
        HttpResponse<String> staffBranches = getWithToken("/api/v1/branches", staffToken);

        assertEquals(HttpStatus.FORBIDDEN.value(), managerAssignment.statusCode());
        assertEquals(HttpStatus.OK.value(), assigned.statusCode());
        assertTrue(staffBranches.body().contains("New restaurant"));
        assertFalse(staffBranches.body().contains(staffBranchCode));
    }

    @Test
    void invalidBranchAssignmentDoesNotRemoveTheUsersExistingMembership() throws Exception {
        String adminToken = tokenFrom(postLogin(ADMIN_EMAIL, ADMIN_PASSWORD).body());
        UUID staffUserId = UUID.nameUUIDFromBytes(STAFF_EMAIL.getBytes(StandardCharsets.UTF_8));
        HttpResponse<String> emptyAssignment = sendJson(
                "PUT", "/api/v1/users/" + staffUserId + "/branches", adminToken,
                "{\"branchIds\":[]}");
        HttpResponse<String> invalidAssignment = sendJson(
                "PUT", "/api/v1/users/" + staffUserId + "/branches", adminToken,
                "{\"branchIds\":[\"" + UUID.randomUUID() + "\"]}");
        HttpResponse<String> staffBranches = getWithToken(
                "/api/v1/branches", tokenFrom(postLogin(STAFF_EMAIL, STAFF_PASSWORD).body()));

        assertEquals(HttpStatus.BAD_REQUEST.value(), emptyAssignment.statusCode());
        assertEquals(HttpStatus.BAD_REQUEST.value(), invalidAssignment.statusCode());
        assertTrue(staffBranches.body().contains(staffBranchCode));
    }

    @Test
    void administratorsSeeAllBranchesAndInactiveBranchesAreHiddenFromStaff() throws Exception {
        String adminToken = tokenFrom(postLogin(ADMIN_EMAIL, ADMIN_PASSWORD).body());
        String staffToken = tokenFrom(postLogin(STAFF_EMAIL, STAFF_PASSWORD).body());
        HttpResponse<String> adminList = getWithToken("/api/v1/branches", adminToken);
        HttpResponse<String> deactivated = sendJson(
                "PATCH", "/api/v1/branches/" + staffBranchId, adminToken,
                "{\"active\":false}");
        HttpResponse<String> inactiveAdminList = getWithToken("/api/v1/branches?includeInactive=true", adminToken);
        HttpResponse<String> staffList = getWithToken("/api/v1/branches", staffToken);
        HttpResponse<String> staffInactiveList = getWithToken(
                "/api/v1/branches?includeInactive=true", staffToken);

        assertEquals(HttpStatus.OK.value(), adminList.statusCode());
        assertTrue(adminList.body().contains(managerBranchCode));
        assertTrue(adminList.body().contains(staffBranchCode));
        assertEquals(HttpStatus.OK.value(), deactivated.statusCode());
        assertTrue(inactiveAdminList.body().contains(staffBranchCode));
        assertFalse(staffList.body().contains(staffBranchCode));
        assertEquals(HttpStatus.FORBIDDEN.value(), staffInactiveList.statusCode());
    }

    @Test
    void catalogueOperationsEnforceRolesAndReturnBranchSpecificStock() throws Exception {
        String managerToken = tokenFrom(postLogin(MANAGER_EMAIL, MANAGER_PASSWORD).body());
        String staffToken = tokenFrom(postLogin(STAFF_EMAIL, STAFF_PASSWORD).body());
        String categoryJson = "{\"name\":\"Dry Goods\",\"description\":\"Pantry products\"}";

        HttpResponse<String> categoryCreated = sendJson("POST", "/api/v1/categories", managerToken, categoryJson);
        assertEquals(HttpStatus.CREATED.value(), categoryCreated.statusCode(), categoryCreated.body());
        UUID categoryId = UUID.fromString(UUID_PATTERN.matcher(categoryCreated.body()).results().findFirst().orElseThrow().group(1));
        assertTrue(categoryCreated.body().contains("\"productCount\":0"));

        HttpResponse<String> denied = sendJson("POST", "/api/v1/categories", staffToken,
                "{\"name\":\"Staff category\"}");
        assertEquals(HttpStatus.FORBIDDEN.value(), denied.statusCode());

        HttpResponse<String> duplicate = sendJson("POST", "/api/v1/categories", managerToken, categoryJson);
        assertEquals(HttpStatus.CONFLICT.value(), duplicate.statusCode());

        HttpResponse<String> product = sendJson("POST", "/api/v1/products", managerToken,
                managerBranchId, "{\"categoryId\":\"" + categoryId
                        + "\",\"sku\":\"flour-01\",\"name\":\"Flour\",\"unitPrice\":2.50}");
        assertEquals(HttpStatus.CREATED.value(), product.statusCode(), product.body());
        assertTrue(product.body().contains("\"sku\":\"FLOUR-01\""));
        assertTrue(product.body().contains("\"quantityOnHand\":0.000"));
        assertTrue(product.body().contains("\"categoryName\":\"Dry Goods\""));
        UUID productId = UUID.fromString(UUID_PATTERN.matcher(product.body()).results().findFirst().orElseThrow().group(1));
        HttpResponse<String> categoryUpdated = sendJson("PATCH", "/api/v1/categories/" + categoryId,
                managerToken, "{\"name\":\"Dry Pantry\"}");
        assertEquals(HttpStatus.OK.value(), categoryUpdated.statusCode(), categoryUpdated.body());
        assertTrue(categoryUpdated.body().contains("\"productCount\":1"));
        HttpResponse<String> productUpdated = sendJson("PATCH", "/api/v1/products/" + productId,
                managerToken, managerBranchId,
                "{\"categoryId\":\"" + categoryId + "\",\"sku\":\"flour-01\",\"name\":\"Bread Flour\",\"unitPrice\":2.75}");
        assertEquals(HttpStatus.OK.value(), productUpdated.statusCode(), productUpdated.body());
        assertTrue(productUpdated.body().contains("Bread Flour"));
        assertTrue(productUpdated.body().contains("\"categoryName\":\"Dry Pantry\""));
        HttpResponse<String> invalidProduct = sendJson("PATCH", "/api/v1/products/" + productId,
                managerToken, managerBranchId,
                "{\"categoryId\":\"" + categoryId + "\",\"sku\":\"flour-01\",\"name\":\"Bread Flour\",\"unitPrice\":-1}");
        assertEquals(HttpStatus.BAD_REQUEST.value(), invalidProduct.statusCode());

        HttpResponse<String> ownBranchProducts = getWithTokenAndBranch("/api/v1/products", managerToken, managerBranchId);
        HttpResponse<String> otherBranchProducts = getWithTokenAndBranch("/api/v1/products", staffToken, staffBranchId);
        assertEquals(HttpStatus.OK.value(), ownBranchProducts.statusCode(), ownBranchProducts.body());
        assertEquals(HttpStatus.OK.value(), otherBranchProducts.statusCode(), otherBranchProducts.body());
        assertTrue(ownBranchProducts.body().contains("FLOUR-01"));
        assertTrue(otherBranchProducts.body().contains("FLOUR-01"), "catalogue is shared between branches");
        assertTrue(Pattern.compile("\"quantityOnHand\":0(?:\\.0+)?").matcher(otherBranchProducts.body()).find());

        HttpResponse<String> missingContext = getWithToken("/api/v1/products", managerToken);
        assertEquals(HttpStatus.BAD_REQUEST.value(), missingContext.statusCode());
    }

    @Test
    void stockMovementsAreAtomicBranchScopedAndCreateThresholdOutboxEvents() throws Exception {
        String managerToken = tokenFrom(postLogin(MANAGER_EMAIL, MANAGER_PASSWORD).body());
        String staffToken = tokenFrom(postLogin(STAFF_EMAIL, STAFF_PASSWORD).body());
        HttpResponse<String> category = sendJson("POST", "/api/v1/categories", managerToken,
                "{\"name\":\"Stock Test Category\"}");
        UUID categoryId = UUID.fromString(UUID_PATTERN.matcher(category.body()).results().findFirst().orElseThrow().group(1));
        HttpResponse<String> product = sendJson("POST", "/api/v1/products", managerToken, managerBranchId,
                "{\"categoryId\":\"" + categoryId + "\",\"sku\":\"stock-test-01\",\"name\":\"Stock Test Flour\",\"unitPrice\":1.00}");
        assertEquals(HttpStatus.CREATED.value(), product.statusCode(), product.body());
        UUID productId = UUID.fromString(UUID_PATTERN.matcher(product.body()).results().findFirst().orElseThrow().group(1));
        executeSql("UPDATE branch_inventory SET minimum_quantity=5 WHERE branch_id='" + managerBranchId + "' AND product_id='" + productId + "'");

        createRejectMovementTrigger();
        HttpResponse<String> rolledBack = sendJson("POST", "/api/v1/stock-movements", managerToken, managerBranchId,
                movementBody(productId,"STOCK_IN","2",null,"initial receipt"));
        dropRejectMovementTrigger();
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), rolledBack.statusCode());
        HttpResponse<String> afterRollback = getWithTokenAndBranch("/api/v1/products?search=stock-test-01",managerToken,managerBranchId);
        assertTrue(Pattern.compile("\"quantityOnHand\":0(?:\\.0+)?").matcher(afterRollback.body()).find(), "quantity update rolls back when movement insertion fails");
        assertEquals(0, movementCount(managerBranchId,productId));

        HttpResponse<String> inbound = sendJson("POST", "/api/v1/stock-movements", managerToken, managerBranchId,
                movementBody(productId,"STOCK_IN","10","RCV-11","supplier delivery"));
        assertEquals(HttpStatus.CREATED.value(),inbound.statusCode(),inbound.body());
        assertTrue(inbound.body().contains("\"quantityAfter\":10.000"));
        HttpResponse<String> outbound = sendJson("POST", "/api/v1/stock-movements", managerToken, managerBranchId,
                movementBody(productId,"STOCK_OUT","6","SALE-3","fulfillment"));
        assertEquals(HttpStatus.CREATED.value(),outbound.statusCode(),outbound.body());
        assertTrue(outbound.body().contains("\"quantityDelta\":-6.000"));
        HttpResponse<String> insufficient = sendJson("POST", "/api/v1/stock-movements", managerToken, managerBranchId,
                movementBody(productId,"STOCK_OUT","5",null,"oversized dispatch"));
        assertEquals(HttpStatus.CONFLICT.value(),insufficient.statusCode());
        HttpResponse<String> adjustmentMissingReason = sendJson("POST", "/api/v1/stock-movements", managerToken, managerBranchId,
                movementBody(productId,"ADJUSTMENT","-1.5",null," "));
        assertEquals(HttpStatus.BAD_REQUEST.value(),adjustmentMissingReason.statusCode());
        HttpResponse<String> adjustment = sendJson("POST", "/api/v1/stock-movements", managerToken, managerBranchId,
                movementBody(productId,"ADJUSTMENT","-1.5","COUNT-1","cycle count"));
        assertEquals(HttpStatus.CREATED.value(),adjustment.statusCode(),adjustment.body());
        assertTrue(adjustment.body().contains("\"quantityAfter\":2.500"));

        HttpResponse<String> movements=getWithTokenAndBranch("/api/v1/stock-movements?productId="+productId,managerToken,managerBranchId);
        assertEquals(HttpStatus.OK.value(),movements.statusCode(),movements.body());
        assertEquals(3,UUID_PATTERN.matcher(movements.body()).results().count());
        assertTrue(movements.body().contains("RCV-11"));
        assertEquals(2,thresholdEventCount(productId));
        assertTrue(thresholdRecipientsInclude(productId, MANAGER_EMAIL));
        assertTrue(thresholdRecipientsInclude(productId, ADMIN_EMAIL));
        HttpResponse<String> crossBranch=getWithTokenAndBranch("/api/v1/stock-movements",staffToken,managerBranchId);
        assertEquals(HttpStatus.NOT_FOUND.value(),crossBranch.statusCode());
    }

    @Test
    void concurrentStockOutRequestsCannotOverdrawTheSameBranchRow() throws Exception {
        String managerToken=tokenFrom(postLogin(MANAGER_EMAIL,MANAGER_PASSWORD).body());
        HttpResponse<String> category=sendJson("POST","/api/v1/categories",managerToken,"{\"name\":\"Concurrency Category\"}");
        UUID categoryId=UUID.fromString(UUID_PATTERN.matcher(category.body()).results().findFirst().orElseThrow().group(1));
        HttpResponse<String> product=sendJson("POST","/api/v1/products",managerToken,managerBranchId,"{\"categoryId\":\""+categoryId+"\",\"sku\":\"race-01\",\"name\":\"Race Product\",\"unitPrice\":1}");
        UUID productId=UUID.fromString(UUID_PATTERN.matcher(product.body()).results().findFirst().orElseThrow().group(1));
        HttpResponse<String> inbound=sendJson("POST","/api/v1/stock-movements",managerToken,managerBranchId,movementBody(productId,"STOCK_IN","5",null,"initial stock"));
        assertEquals(HttpStatus.CREATED.value(),inbound.statusCode(),inbound.body());
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var first=pool.submit(()->sendJson("POST","/api/v1/stock-movements",managerToken,managerBranchId,movementBody(productId,"STOCK_OUT","4",null,"concurrent dispatch")));
            var second=pool.submit(()->sendJson("POST","/api/v1/stock-movements",managerToken,managerBranchId,movementBody(productId,"STOCK_OUT","4",null,"concurrent dispatch")));
            int statusA=first.get().statusCode(),statusB=second.get().statusCode();
            assertTrue((statusA==201&&statusB==409)||(statusA==409&&statusB==201),"one request succeeds and one observes insufficient stock: "+statusA+", "+statusB);
        } finally { pool.shutdownNow(); }
        HttpResponse<String> remaining=getWithTokenAndBranch("/api/v1/products?search=race-01",managerToken,managerBranchId);
        assertTrue(remaining.body().contains("\"quantityOnHand\":1.000"),remaining.body());
        assertEquals(2,movementCount(managerBranchId,productId));
    }

    @Test
    void dashboardAndReportsUseAuthorizedBranchInventoryAndRecordedMovements() throws Exception {
        String managerToken = tokenFrom(postLogin(MANAGER_EMAIL, MANAGER_PASSWORD).body());
        String staffToken = tokenFrom(postLogin(STAFF_EMAIL, STAFF_PASSWORD).body());
        String adminToken = tokenFrom(postLogin(ADMIN_EMAIL, ADMIN_PASSWORD).body());
        HttpResponse<String> category = sendJson("POST", "/api/v1/categories", managerToken,
                "{\"name\":\"Report Pantry\"}");
        UUID categoryId = UUID.fromString(UUID_PATTERN.matcher(category.body()).results().findFirst().orElseThrow().group(1));
        HttpResponse<String> product = sendJson("POST", "/api/v1/products", managerToken, managerBranchId,
                "{\"categoryId\":\"" + categoryId + "\",\"sku\":\"report-01\",\"name\":\"Report Flour\",\"unitPrice\":2.5}");
        UUID productId = UUID.fromString(UUID_PATTERN.matcher(product.body()).results().findFirst().orElseThrow().group(1));
        try (Connection connection = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             var update = connection.prepareStatement("UPDATE branch_inventory SET minimum_quantity=5 WHERE branch_id=? AND product_id=?")) {
            update.setObject(1, managerBranchId); update.setObject(2, productId); assertEquals(1, update.executeUpdate());
        }
        HttpResponse<String> stock = sendJson("POST", "/api/v1/stock-movements", managerToken, managerBranchId,
                movementBody(productId, "STOCK_IN", "4", "RPT-1", "report fixture"));
        assertEquals(HttpStatus.CREATED.value(), stock.statusCode(), stock.body());

        HttpResponse<String> report = getWithTokenAndBranch("/api/v1/reports?days=30&bucket=day&deadStockDays=60", managerToken, managerBranchId);
        assertEquals(HttpStatus.OK.value(), report.statusCode(), report.body());
        assertTrue(report.body().contains("\"lowStockProducts\":1"), report.body());
        assertTrue(report.body().contains("\"inventoryValue\":10"), report.body());
        assertTrue(report.body().contains("\"reorderQuantity\":1.000"), report.body());
        assertTrue(report.body().contains("\"inbound\":4.000"), report.body());

        HttpResponse<String> dashboard = getWithTokenAndBranch("/api/v1/dashboard/summary", staffToken, staffBranchId);
        assertEquals(HttpStatus.OK.value(), dashboard.statusCode(), dashboard.body());
        assertTrue(Pattern.compile("\\\"totalProducts\\\":[1-9][0-9]*").matcher(dashboard.body()).find(), dashboard.body());
        assertEquals(HttpStatus.FORBIDDEN.value(), getWithTokenAndBranch("/api/v1/reports", staffToken, staffBranchId).statusCode());
        assertEquals(HttpStatus.NOT_FOUND.value(), getWithTokenAndBranch("/api/v1/reports", managerToken, staffBranchId).statusCode());
        HttpResponse<String> globalReport = getWithToken("/api/v1/reports", adminToken);
        assertEquals(HttpStatus.OK.value(), globalReport.statusCode(), globalReport.body());
        assertTrue(globalReport.body().contains("Report Flour"));
    }

    @Test
    void administratorsProvisionUsersAndOnlyAdministratorsCanManageAccounts() throws Exception {
        String adminToken=tokenFrom(postLogin(ADMIN_EMAIL,ADMIN_PASSWORD).body());
        String staffToken=tokenFrom(postLogin(STAFF_EMAIL,STAFF_PASSWORD).body());
        String email="new.manager."+UUID.randomUUID().toString().substring(0,8)+"@example.test";
        String payload="{\"displayName\":\"New Branch Manager\",\"email\":\""+email+"\",\"password\":\"secure-initial-password\",\"role\":\"INVENTORY_MANAGER\",\"branchIds\":[\""+managerBranchId+"\"]}";
        HttpResponse<String> created=sendJson("POST","/api/v1/users",adminToken,payload);
        assertEquals(HttpStatus.CREATED.value(),created.statusCode(),created.body());
        assertTrue(created.body().contains("INVENTORY_MANAGER"));
        assertTrue(created.body().contains(managerBranchCode));
        assertEquals(HttpStatus.OK.value(),getWithToken("/api/v1/users",adminToken).statusCode());
        assertEquals(HttpStatus.FORBIDDEN.value(),getWithToken("/api/v1/users",staffToken).statusCode());
        assertEquals(HttpStatus.FORBIDDEN.value(),sendJson("POST","/api/v1/users",staffToken,payload).statusCode());
        assertEquals(HttpStatus.OK.value(),postLogin(email,"secure-initial-password").statusCode());
        UUID createdId=UUID.fromString(UUID_PATTERN.matcher(created.body()).results().findFirst().orElseThrow().group(1));
        HttpResponse<String> deactivated=sendJson("PATCH","/api/v1/users/"+createdId,adminToken,"{\"enabled\":false}");
        assertEquals(HttpStatus.OK.value(),deactivated.statusCode(),deactivated.body());
        assertTrue(deactivated.body().contains("\"enabled\":false"));
        assertEquals(HttpStatus.UNAUTHORIZED.value(),postLogin(email,"secure-initial-password").statusCode());
        UUID adminId=userIdByEmail(ADMIN_EMAIL);
        assertEquals(HttpStatus.BAD_REQUEST.value(),sendJson("PATCH","/api/v1/users/"+adminId,adminToken,"{\"role\":\"INVENTORY_MANAGER\"}").statusCode());
    }

    @Test
    void concurrentAdministratorChangesCannotRemoveTheLastActiveAdministrator() throws Exception {
        String adminToken=tokenFrom(postLogin(ADMIN_EMAIL,ADMIN_PASSWORD).body());
        String secondEmail="second.admin."+UUID.randomUUID().toString().substring(0,8)+"@example.test";
        HttpResponse<String> second=sendJson("POST","/api/v1/users",adminToken,"{\"displayName\":\"Second Administrator\",\"email\":\""+secondEmail+"\",\"password\":\"secure-admin-password\",\"role\":\"SYSTEM_ADMINISTRATOR\",\"branchIds\":[]}");
        assertEquals(HttpStatus.CREATED.value(),second.statusCode(),second.body());
        UUID firstId=userIdByEmail(ADMIN_EMAIL),secondId=UUID.fromString(UUID_PATTERN.matcher(second.body()).results().findFirst().orElseThrow().group(1));
        String secondToken=tokenFrom(postLogin(secondEmail,"secure-admin-password").body());
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try{
            var first=pool.submit(()->sendJson("PATCH","/api/v1/users/"+secondId,adminToken,"{\"enabled\":false}"));
            var other=pool.submit(()->sendJson("PATCH","/api/v1/users/"+firstId,secondToken,"{\"enabled\":false}"));
            int statusA=first.get().statusCode(),statusB=other.get().statusCode();
            assertTrue((statusA==200&&statusB==400)||(statusA==400&&statusB==200),"one administrator change succeeds and the other preserves the final account: "+statusA+", "+statusB);
            try(Connection connection=DriverManager.getConnection(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword());var statement=connection.prepareStatement("SELECT COUNT(DISTINCT u.id) FROM users u JOIN user_roles ur ON ur.user_id=u.id JOIN roles r ON r.id=ur.role_id WHERE u.enabled AND r.name='SYSTEM_ADMINISTRATOR'" );var rows=statement.executeQuery()){
                assertTrue(rows.next());assertTrue(rows.getInt(1)>=1);
            }
        }finally{pool.shutdownNow();}
    }

    @Test
    void anyAuthenticatedUserCanUpdateOwnProfileAndChangePassword() throws Exception {
        String staffToken = tokenFrom(postLogin(STAFF_EMAIL, STAFF_PASSWORD).body());
        HttpResponse<String> me = getWithToken("/api/v1/auth/me", staffToken);
        assertEquals(HttpStatus.OK.value(), me.statusCode(), me.body());
        assertTrue(me.body().contains(STAFF_EMAIL));

        HttpResponse<String> updated = sendJson("PATCH", "/api/v1/auth/me", staffToken, "{\"displayName\":\"Updated Staff Name\"}");
        assertEquals(HttpStatus.OK.value(), updated.statusCode(), updated.body());
        assertTrue(updated.body().contains("Updated Staff Name"));

        assertEquals(HttpStatus.BAD_REQUEST.value(),
                sendJson("POST", "/api/v1/auth/change-password", staffToken,
                        "{\"currentPassword\":\"wrong-password\",\"newPassword\":\"new-strong-password-123\"}").statusCode());
        assertEquals(HttpStatus.BAD_REQUEST.value(),
                sendJson("POST", "/api/v1/auth/change-password", staffToken,
                        "{\"currentPassword\":\"" + STAFF_PASSWORD + "\",\"newPassword\":\"short\"}").statusCode());

        HttpResponse<String> changed = sendJson("POST", "/api/v1/auth/change-password", staffToken,
                "{\"currentPassword\":\"" + STAFF_PASSWORD + "\",\"newPassword\":\"new-strong-password-123\"}");
        assertEquals(HttpStatus.NO_CONTENT.value(), changed.statusCode(), changed.body());
        assertEquals(HttpStatus.UNAUTHORIZED.value(), postLogin(STAFF_EMAIL, STAFF_PASSWORD).statusCode());
        HttpResponse<String> relogin = postLogin(STAFF_EMAIL, "new-strong-password-123");
        assertEquals(HttpStatus.OK.value(), relogin.statusCode(), relogin.body());
        String newStaffToken = tokenFrom(relogin.body());
        assertEquals(HttpStatus.NO_CONTENT.value(),
                sendJson("POST", "/api/v1/auth/change-password", newStaffToken,
                        "{\"currentPassword\":\"new-strong-password-123\",\"newPassword\":\"" + STAFF_PASSWORD + "\"}").statusCode());
    }

    @Test
    void productMinimumThresholdAndOutOfStockTransitionWorkPerBranch() throws Exception {
        String managerToken = tokenFrom(postLogin(MANAGER_EMAIL, MANAGER_PASSWORD).body());
        HttpResponse<String> cat = sendJson("POST", "/api/v1/categories", managerToken, "{\"name\":\"Threshold Cat " + UUID.randomUUID().toString().substring(0, 6) + "\",\"description\":\"test\"}");
        assertEquals(HttpStatus.CREATED.value(), cat.statusCode(), cat.body());
        UUID categoryId = UUID.fromString(UUID_PATTERN.matcher(cat.body()).results().findFirst().orElseThrow().group(1));

        String sku = "THR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        HttpResponse<String> created = sendJson("POST", "/api/v1/products", managerToken, managerBranchId,
                "{\"categoryId\":\"" + categoryId + "\",\"sku\":\"" + sku + "\",\"name\":\"Threshold Oil\",\"description\":\"Olive oil\",\"unitPrice\":18.50,\"minimumQuantity\":5}");
        assertEquals(HttpStatus.CREATED.value(), created.statusCode(), created.body());
        assertTrue(created.body().contains("\"minimumQuantity\":5"), created.body());
        UUID productId = UUID.fromString(UUID_PATTERN.matcher(created.body()).results().findFirst().orElseThrow().group(1));

        HttpResponse<String> stockIn = sendJson("POST", "/api/v1/stock-movements", managerToken, managerBranchId,
                movementBody(productId, "STOCK_IN", "3", "REF-1", "initial stock"));
        assertEquals(HttpStatus.CREATED.value(), stockIn.statusCode(), stockIn.body());
        assertTrue(stockIn.body().contains("\"status\":\"LOW_STOCK\""), stockIn.body());

        HttpResponse<String> stockOut = sendJson("POST", "/api/v1/stock-movements", managerToken, managerBranchId,
                movementBody(productId, "STOCK_OUT", "3", "REF-2", "used all"));
        assertEquals(HttpStatus.CREATED.value(), stockOut.statusCode(), stockOut.body());
        assertTrue(stockOut.body().contains("\"status\":\"OUT_OF_STOCK\""), stockOut.body());
        assertTrue(stockOut.body().contains("\"quantityAfter\":0"), stockOut.body());
    }

    private static String movementBody(UUID productId,String type,String quantity,String reference,String reason){
        return "{\"productId\":\""+productId+"\",\"movementType\":\""+type+"\",\"quantity\":"+quantity+",\"reference\":"+(reference==null?"null":"\""+reference+"\"")+",\"reason\":\""+reason+"\"}";
    }

    private void executeSql(String sql) throws Exception { try(Connection c=DriverManager.getConnection(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword());var s=c.createStatement()){s.execute(sql);} }
    private void createRejectMovementTrigger() throws Exception {executeSql("CREATE FUNCTION reject_stock_test_movement() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'forced movement failure'; END $$; CREATE TRIGGER reject_stock_test_movement BEFORE INSERT ON stock_movements FOR EACH ROW EXECUTE FUNCTION reject_stock_test_movement()");}
    private void dropRejectMovementTrigger() throws Exception {executeSql("DROP TRIGGER reject_stock_test_movement ON stock_movements; DROP FUNCTION reject_stock_test_movement()");}
    private int movementCount(UUID branchId,UUID productId) throws Exception {try(Connection c=DriverManager.getConnection(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword());var s=c.prepareStatement("SELECT COUNT(*) FROM stock_movements WHERE branch_id=? AND product_id=?")){s.setObject(1,branchId);s.setObject(2,productId);try(ResultSet r=s.executeQuery()){r.next();return r.getInt(1);}}}
    private UUID userIdByEmail(String email) throws Exception {try(Connection c=DriverManager.getConnection(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword());var s=c.prepareStatement("SELECT id FROM users WHERE email=?")){s.setString(1,email);try(ResultSet r=s.executeQuery()){assertTrue(r.next());return r.getObject(1,UUID.class);}}}
    private int thresholdEventCount(UUID productId) throws Exception {try(Connection c=DriverManager.getConnection(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword());var s=c.prepareStatement("SELECT COUNT(*) FROM outbox_events WHERE aggregate_id=? AND event_type='STOCK_THRESHOLD_TRANSITION'")){s.setObject(1,productId);try(ResultSet r=s.executeQuery()){r.next();return r.getInt(1);}}}
    private boolean thresholdRecipientsInclude(UUID productId,String email) throws Exception {try(Connection c=DriverManager.getConnection(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword());var s=c.prepareStatement("SELECT bool_or(jsonb_exists(payload->'recipientUserIds',(SELECT id::text FROM users WHERE email=?))) FROM outbox_events WHERE aggregate_id=? AND event_type='STOCK_THRESHOLD_TRANSITION'")){s.setString(1,email);s.setObject(2,productId);try(ResultSet r=s.executeQuery()){r.next();return r.getBoolean(1);}}}

    private HttpResponse<String> postLogin(String email, String password) throws Exception {
        String json = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        HttpRequest request = HttpRequest.newBuilder(uri("/api/v1/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> getWithToken(String path, String token) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .GET()
                .build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> getWithTokenAndBranch(String path, String token, UUID branchId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header("X-Branch-Id", branchId.toString()).GET().build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> sendJson(String method, String path, String token, UUID branchId, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header("X-Branch-Id", branchId.toString())
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json)).build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> sendJson(String method, String path, String token, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json))
                .build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static UUID insertBranch(Connection connection, String code, String name) throws Exception {
        UUID id = UUID.randomUUID();
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO branches (id, code, name) VALUES (?, ?, ?)")) {
            statement.setObject(1, id);
            statement.setString(2, code);
            statement.setString(3, name);
            statement.executeUpdate();
        }
        return id;
    }

    private static void assignBranch(Connection connection, String email, UUID branchId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO user_branches (user_id, branch_id)
                SELECT id, ? FROM users WHERE email = ?
                """)) {
            statement.setObject(1, branchId);
            statement.setString(2, email);
            assertEquals(1, statement.executeUpdate());
        }
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String tokenFrom(String json) {
        Matcher matcher = TOKEN_PATTERN.matcher(json);
        assertTrue(matcher.find(), "login response should contain an access token");
        return matcher.group(1);
    }

    private static String tokenWithAudience(String audience) {
        RSAKey signingJwk = new RSAKey.Builder((java.security.interfaces.RSAPublicKey) JWT_KEY_PAIR.getPublic())
                .privateKey((java.security.interfaces.RSAPrivateKey) JWT_KEY_PAIR.getPrivate())
                .algorithm(JWSAlgorithm.RS256)
                .keyID(JwtSecurityConfiguration.JWT_KEY_ID)
                .build();
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(signingJwk)));
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JWT_ISSUER)
                .subject(UUID.randomUUID().toString())
                .audience(List.of(audience))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of("INVENTORY_MANAGER"))
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
                .keyId(JwtSecurityConfiguration.JWT_KEY_ID)
                .build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private static void addUser(
            Connection connection, String email, String password, String displayName,
            boolean enabled, String roleName) throws Exception {
        UUID userId = UUID.nameUUIDFromBytes(email.getBytes(StandardCharsets.UTF_8));
        String passwordHash = "{bcrypt}" + new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                .encode(password);
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO users (id, email, password_hash, display_name, enabled) VALUES (?, ?, ?, ?, ?) "
                        + "ON CONFLICT (id) DO UPDATE SET password_hash = EXCLUDED.password_hash, "
                        + "display_name = EXCLUDED.display_name, enabled = EXCLUDED.enabled")) {
            insert.setObject(1, userId);
            insert.setString(2, email);
            insert.setString(3, passwordHash);
            insert.setString(4, displayName);
            insert.setBoolean(5, enabled);
            insert.executeUpdate();
        }
        UUID roleId;
        try (PreparedStatement query = connection.prepareStatement("SELECT id FROM roles WHERE name = ?")) {
            query.setString(1, roleName);
            try (ResultSet result = query.executeQuery()) {
                assertTrue(result.next());
                roleId = result.getObject("id", UUID.class);
            }
        }
        try (PreparedStatement assign = connection.prepareStatement(
                "INSERT INTO user_roles (user_id, role_id) VALUES (?, ?) ON CONFLICT DO NOTHING")) {
            assign.setObject(1, userId);
            assign.setObject(2, roleId);
            assign.executeUpdate();
        }
    }

    private static KeyPair createJwtKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ProtectedRouteConfiguration {
        @Bean
        ProtectedTestController protectedTestController() {
            return new ProtectedTestController();
        }
    }

    @RestController
    static class ProtectedTestController {
        @GetMapping("/api/test-auth/manager")
        @PreAuthorize("hasRole('INVENTORY_MANAGER')")
        String managerOnly() {
            return "manager access";
        }
    }
}
