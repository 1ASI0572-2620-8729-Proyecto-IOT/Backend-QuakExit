package com.terraguard.quakexit.acceptance;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.Optional;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.terraguard.quakexit.b2b.controller.B2bController;
import com.terraguard.quakexit.b2b.dto.B2bDtos.BuildingDashboardResponse;
import com.terraguard.quakexit.b2b.dto.B2bDtos.BulkRegisterResponse;
import com.terraguard.quakexit.b2b.dto.B2bDtos.DeviceHealthMetrics;
import com.terraguard.quakexit.b2b.service.B2bDeviceService;
import com.terraguard.quakexit.b2b.service.BuildingService;
import com.terraguard.quakexit.b2b.service.BuildingUnitService;
import com.terraguard.quakexit.common.enums.DomainEnums.Role;
import com.terraguard.quakexit.common.error.GlobalExceptionHandler;
import com.terraguard.quakexit.common.exception.ApiExceptions.DuplicateResourceException;
import com.terraguard.quakexit.common.exception.ApiExceptions.InvalidCredentialsException;
import com.terraguard.quakexit.common.exception.ApiExceptions.InvalidCsvException;
import com.terraguard.quakexit.common.exception.ApiExceptions.InvalidScheduleDateException;
import com.terraguard.quakexit.device.controller.DeviceController;
import com.terraguard.quakexit.device.dto.DeviceDtos.BindRequest;
import com.terraguard.quakexit.device.dto.DeviceDtos.DeviceResponse;
import com.terraguard.quakexit.device.service.DeviceService;
import com.terraguard.quakexit.device.service.EmergencyTestService;
import com.terraguard.quakexit.iam.controller.AuthController;
import com.terraguard.quakexit.iam.dto.AuthDtos.AuthResponse;
import com.terraguard.quakexit.iam.dto.AuthDtos.LoginRequest;
import com.terraguard.quakexit.iam.dto.AuthDtos.RegisterRequest;
import com.terraguard.quakexit.iam.entity.User;
import com.terraguard.quakexit.iam.repository.UserRepository;
import com.terraguard.quakexit.iam.service.AuthService;
import com.terraguard.quakexit.simulation.controller.SimulationController;
import com.terraguard.quakexit.simulation.dto.SimulationDtos.ScheduleDrillResponse;
import com.terraguard.quakexit.simulation.service.SimulationService;
import com.terraguard.quakexit.subscription.service.SubscriptionService;

import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class QuakExitStepDefinitions {
    private static final String EMAIL = "resident@example.com";
    private static final String PASSWORD = "ValidPass1";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private AuthService authService;
    private DeviceService deviceService;
    private EmergencyTestService emergencyTestService;
    private UserRepository userRepository;
    private SubscriptionService subscriptions;
    private MockMvc mockMvc;
    private User resident;
    private org.springframework.test.web.servlet.MvcResult result;
    private DeviceResponse linkedDevice;
    private B2bDeviceService b2bDevices;
    private BuildingService buildings;
    private BuildingUnitService buildingUnits;
    private SimulationService simulations;
    private User supervisor;
    private String dashboardPrincipalEmail;

    @Before
    public void setUp() {
        authService = mock(AuthService.class);
        deviceService = mock(DeviceService.class);
        emergencyTestService = mock(EmergencyTestService.class);
        userRepository = mock(UserRepository.class);
        subscriptions = mock(SubscriptionService.class);
        b2bDevices = mock(B2bDeviceService.class);
        buildings = mock(BuildingService.class);
        buildingUnits = mock(BuildingUnitService.class);
        simulations = mock(SimulationService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                new AuthController(authService),
                new DeviceController(deviceService, emergencyTestService, userRepository, subscriptions),
                new B2bController(b2bDevices, buildingUnits, buildings, userRepository, subscriptions),
                new SimulationController(simulations, userRepository, subscriptions))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        resident = User.builder().fullName("Test Resident").email(EMAIL)
                .passwordHash("encoded-password").role(Role.HOMEOWNER).build();
        resident.setId(1L);
        linkedDevice = new DeviceResponse(10L, "HUB-001", "AA:BB:CC:DD:EE:FF", "Living room",
                null, null, null, null, null, null, null);
        supervisor = User.builder().fullName("Test Supervisor").email("supervisor@example.com")
                .passwordHash("encoded-password").role(Role.B2B_SUPERVISOR).build();
        supervisor.setId(2L);
    }

    @Given("a resident with an email that is not registered")
    public void residentEmailIsNotRegistered() {
        when(userRepository.existsByEmailIgnoreCase(EMAIL)).thenReturn(false);
        when(authService.register(any(RegisterRequest.class))).thenReturn(
                new AuthResponse("registration-token", 86_400_000L, 1L, resident.getFullName(),
                        EMAIL, Role.HOMEOWNER));
    }

    @When("the resident sends a registration request with valid data")
    @When("the resident sends a registration request")
    public void sendRegistrationRequest() throws Exception {
        RegisterRequest request = new RegisterRequest(
                resident.getFullName(), EMAIL, PASSWORD, "+51999999999", null);
        try {
            result = mockMvc.perform(post("/api/v1/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andReturn();
        } catch (Exception ex) {
            throw unwrap(ex);
        }
    }

    @Given("a resident with an email that is already registered")
    public void residentEmailIsAlreadyRegistered() {
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new DuplicateResourceException("El email ya esta registrado"));
    }

    @Given("a registered resident")
    public void registeredResident() {
        when(authService.login(any(LoginRequest.class))).thenReturn(
                new AuthResponse("access-token", 86_400_000L, 1L, resident.getFullName(),
                        EMAIL, Role.HOMEOWNER));
    }

    @When("the resident sends a login request with correct credentials")
    public void sendLoginWithCorrectCredentials() throws Exception {
        sendLoginRequest(PASSWORD);
    }

    @When("the resident sends a login request with a wrong password")
    public void sendLoginWithWrongPassword() throws Exception {
        when(authService.login(any(LoginRequest.class))).thenThrow(new InvalidCredentialsException());
        sendLoginRequest("WrongPass1");
    }

    private void sendLoginRequest(String password) throws Exception {
        LoginRequest request = new LoginRequest(EMAIL, password);
        try {
            result = mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andReturn();
        } catch (Exception ex) {
            throw unwrap(ex);
        }
    }

    @Given("an authenticated resident and an unlinked device code")
    public void authenticatedResidentAndDeviceCode() {
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(resident));
        when(deviceService.bind(any(BindRequest.class), eq(resident))).thenReturn(linkedDevice);
    }

    @Given("an authenticated resident and a device code that is already linked")
    public void authenticatedResidentAndAlreadyLinkedDeviceCode() {
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(resident));
        when(deviceService.bind(any(BindRequest.class), eq(resident)))
                .thenThrow(new DuplicateResourceException("El dispositivo ya pertenece a otro usuario"));
    }

    @When("the resident sends a link request with the device code")
    public void sendDeviceLinkRequest() throws Exception {
        BindRequest request = new BindRequest("HUB-001", "AA:BB:CC:DD:EE:FF", "Living room");
        try {
            result = mockMvc.perform(post("/api/v1/devices/bind")
                    .principal(new UsernamePasswordAuthenticationToken(EMAIL, null))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andReturn();
        } catch (Exception ex) {
            throw unwrap(ex);
        }
    }

    @Given("an authenticated user with role B2B_SUPERVISOR")
    public void authenticatedSupervisor() {
        when(userRepository.findByEmailIgnoreCase(supervisor.getEmail())).thenReturn(Optional.of(supervisor));
        dashboardPrincipalEmail = supervisor.getEmail();
    }

    @Given("an authenticated B2B_SUPERVISOR")
    public void authenticatedSupervisorForDrill() {
        authenticatedSupervisor();
    }

    @Given("an authenticated B2B_SUPERVISOR with a valid CSV containing 10 device MAC addresses")
    public void authenticatedSupervisorWithValidCsv() {
        authenticatedSupervisor();
        when(b2bDevices.bulkRegisterCsv(eq(1L), any(org.springframework.web.multipart.MultipartFile.class),
                eq(supervisor)))
                .thenReturn(new BulkRegisterResponse(10, 0));
    }

    @Given("an authenticated B2B_SUPERVISOR with a CSV containing malformed rows")
    public void authenticatedSupervisorWithCorruptedCsv() {
        authenticatedSupervisor();
        when(b2bDevices.bulkRegisterCsv(eq(1L), any(org.springframework.web.multipart.MultipartFile.class),
                eq(supervisor)))
                .thenThrow(new InvalidCsvException("El archivo CSV contiene filas invalidas", java.util.List.of(2)));
    }

    @Given("an authenticated user with role RESIDENT")
    public void authenticatedResident() {
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(resident));
        dashboardPrincipalEmail = EMAIL;
    }

    @When("the supervisor requests the building dashboard overview")
    @When("the resident requests the building dashboard overview")
    public void requestDashboard() throws Exception {
        when(buildings.dashboard(any(User.class))).thenReturn(new BuildingDashboardResponse(
                10, 8, 1, 1,
                java.util.Map.of("P1", new DeviceHealthMetrics(10, 8, 1, 1)),
                java.util.Map.of("Tower A", new DeviceHealthMetrics(10, 8, 1, 1))));
        try {
            result = mockMvc.perform(get("/api/v1/b2b/dashboard/overview")
                    .principal(new UsernamePasswordAuthenticationToken(dashboardPrincipalEmail, null)))
                    .andReturn();
        } catch (Exception ex) {
            throw unwrap(ex);
        }
    }

    @Then("the response includes device health metrics grouped by floor and tower")
    public void dashboardIncludesHealthMetrics() throws Exception {
        responseHasStatus(200);
        String body = result.getResponse().getContentAsString();
        org.hamcrest.MatcherAssert.assertThat(body, org.hamcrest.Matchers.containsString("\"floors\""));
        org.hamcrest.MatcherAssert.assertThat(body, org.hamcrest.Matchers.containsString("\"towers\""));
    }

    @Then("the system responds with status 403 Forbidden")
    public void forbiddenStatus() throws Exception {
        responseHasStatus(403);
    }

    @When("the supervisor uploads the CSV batch file")
    public void uploadCsvBatch() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "devices.csv", "text/csv",
                "deviceCode,macAddress,alias\nHUB-001,AA:BB:CC:DD:EE:FF,Hall"
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        try {
            result = mockMvc.perform(multipart("/api/v1/b2b/devices/bulk-register-csv")
                    .file(file).param("buildingId", "1")
                    .principal(new UsernamePasswordAuthenticationToken(supervisor.getEmail(), null)))
                    .andReturn();
        } catch (Exception ex) {
            throw unwrap(ex);
        }
    }

    @Then("the system responds with status 201 and registers all 10 devices")
    public void csvRegistersTenDevices() throws Exception {
        responseHasStatus(201);
        org.hamcrest.MatcherAssert.assertThat(result.getResponse().getContentAsString(),
                org.hamcrest.Matchers.containsString("\"registered\":10"));
    }

    @Then("the system responds with status 400 and reports the invalid rows")
    public void csvReportsInvalidRows() throws Exception {
        responseHasStatus(400);
        org.hamcrest.MatcherAssert.assertThat(result.getResponse().getContentAsString(),
                org.hamcrest.Matchers.containsString("\"invalidRows\""));
    }

    @When("the supervisor submits a drill scheduled for a future date and time")
    public void scheduleFutureDrill() throws Exception {
        java.time.Instant future = java.time.Instant.now().plus(java.time.Duration.ofDays(1));
        when(simulations.schedule(any(com.terraguard.quakexit.simulation.dto.SimulationDtos.ScheduleDrillRequest.class),
                eq(supervisor)))
                .thenReturn(new ScheduleDrillResponse(1L, 1L, future, "PENDING"));
        sendScheduleRequest(future);
    }

    @When("the supervisor submits a drill with a past date")
    public void schedulePastDrill() throws Exception {
        java.time.Instant past = java.time.Instant.now().minus(java.time.Duration.ofDays(1));
        when(simulations.schedule(any(com.terraguard.quakexit.simulation.dto.SimulationDtos.ScheduleDrillRequest.class),
                eq(supervisor)))
                .thenThrow(new InvalidScheduleDateException("La fecha del simulacro no puede estar en el pasado"));
        sendScheduleRequest(past);
    }

    private void sendScheduleRequest(java.time.Instant scheduledAt) throws Exception {
        String json = "{\"buildingId\":1,\"scheduledAt\":\"" + scheduledAt.toString() + "\"}";
        try {
            result = mockMvc.perform(post("/api/v1/simulations/schedule")
                    .principal(new UsernamePasswordAuthenticationToken(supervisor.getEmail(), null))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json))
                    .andReturn();
        } catch (Exception ex) {
            throw unwrap(ex);
        }
    }

    @Then("the system responds with status 201 and confirms the scheduled drill")
    public void drillScheduled() throws Exception {
        responseHasStatus(201);
        org.hamcrest.MatcherAssert.assertThat(result.getResponse().getContentAsString(),
                org.hamcrest.Matchers.containsString("\"status\":\"PENDING\""));
    }

    @Then("the system responds with status 400 with an invalid date warning")
    public void drillPastRejected() throws Exception {
        responseHasStatus(400);
        org.hamcrest.MatcherAssert.assertThat(result.getResponse().getContentAsString(),
                org.hamcrest.Matchers.containsString("pasado"));
    }

    @Then("the system responds with status {int}")
    public void responseHasStatus(int status) throws Exception {
        org.hamcrest.MatcherAssert.assertThat(result.getResponse().getStatus(),
                org.hamcrest.Matchers.equalTo(status));
    }

    @Then("the system responds with status 200 and an access token")
    public void successfulLoginResponse() throws Exception {
        responseHasStatus(200);
        org.hamcrest.MatcherAssert.assertThat(result.getResponse().getContentAsString(),
                org.hamcrest.Matchers.containsString("\"token\":\"access-token\""));
    }

    @Then("the account is created")
    public void accountIsCreated() {
        verify(authService).register(any(RegisterRequest.class));
    }

    @Then("the device is associated with the resident")
    public void deviceIsAssociated() {
        verify(deviceService).bind(any(BindRequest.class), eq(resident));
    }

    private RuntimeException unwrap(Exception ex) {
        if (ex instanceof RuntimeException runtimeException)
            return runtimeException;
        return new RuntimeException(ex);
    }
}
