package com.coffeeshop.client.e2e;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withHint;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.UiAutomation;
import android.content.Context;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.espresso.matcher.ViewMatchers.Visibility;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.data.ProductRepository;
import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.data.CartRepository;
import com.coffeeshop.client.data.OptionsConfig;
import com.coffeeshop.client.model.SelectedOptions;
import com.coffeeshop.client.ui.auth.LoginActivity;
import com.coffeeshop.client.ui.auth.OnboardingActivity;
import com.coffeeshop.client.ui.auth.RegisterActivity;
import com.coffeeshop.client.ui.home.CartActivity;
import com.coffeeshop.client.ui.home.HomeActivity;
import com.coffeeshop.client.ui.home.MenuActivity;
import com.coffeeshop.client.ui.home.OrdersActivity;

import org.hamcrest.Matcher;
import org.hamcrest.Matchers;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.Before;
import org.junit.runner.RunWith;
import org.junit.runners.MethodSorters;

import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.InputStreamReader;
import java.io.BufferedReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;

@RunWith(AndroidJUnit4.class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public final class MainFlowE2ETest {
    private static final String EMAIL = "e2e_app_" + System.currentTimeMillis() + "@moc.vn";
    private static final String PASSWORD = "Test1234";
    private static final long VIEW_TIMEOUT_MS = 15_000;
    private static final String SCREEN_DIR = "/sdcard/Pictures/coffee-e2e";

    @Before public void wakeEmulator() throws Exception {
        UiAutomation automation = InstrumentationRegistry.getInstrumentation().getUiAutomation();
        automation.executeShellCommand("input keyevent KEYCODE_WAKEUP").close();
        automation.executeShellCommand("wm dismiss-keyguard").close();
    }

    @Test
    public void testE2E00_onboardingRegisterLinkOpensEmptyRegister() {
        try (ActivityScenario<OnboardingActivity> ignored = ActivityScenario.launch(OnboardingActivity.class)) {
            onView(withId(R.id.tvRegisterLink)).perform(click());
            waitForView(R.id.registerButton);
            onView(withId(R.id.registerEmailInput)).check(matches(withText("")));
        }
    }

    @Test
    public void testE2E00B_registerBirthdayWheelSetsFormattedDate() {
        try (ActivityScenario<RegisterActivity> ignored = ActivityScenario.launch(RegisterActivity.class)) {
            onView(withId(R.id.birthDateInput)).perform(click());
            waitForView(R.id.birthSheetDoneButton);
            onView(withId(R.id.birthSheetDoneButton)).perform(click());
            waitForView(R.id.birthDateInput);
            onView(withId(R.id.birthDateInput)).check((view, noViewFoundException) -> {
                if (noViewFoundException != null) throw noViewFoundException;
                String text = ((TextView) view).getText().toString();
                assertTrue("Expected dd/MM/yyyy, got: " + text, text.matches("\\d{2}/\\d{2}/\\d{4}"));
            });
        }
    }

    @Test
    public void testE2E01_registerNewAccount() {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            try {
                onView(withId(R.id.registerAction)).perform(click());
                waitForView(R.id.registerButton);
                type(R.id.nameInput, "E2E Test User");
                type(R.id.registerEmailInput, EMAIL);
                type(R.id.registerPasswordInput, PASSWORD);
                type(R.id.confirmPasswordInput, PASSWORD);
                onView(withId(R.id.termsCheckBox)).perform(click());
                onView(withId(R.id.registerButton)).perform(scrollTo(), click());
                waitForView(R.id.homeBrandName);
                assertViewDisplayed(R.id.homeBrandName);
            } finally {
                capture("E2E-01");
            }
        }
    }

    @Test
    public void testE2E02_logoutAndLoginAgain() throws Exception {
        createTestAccountViaApi();
        try (ActivityScenario<HomeActivity> ignored = ActivityScenario.launch(HomeActivity.class)) {
            try {
                onView(withId(R.id.navProfileItem)).perform(click());
                if (viewExists(withId(R.id.profileLogoutButton))) {
                    onView(withId(R.id.profileLogoutButton)).perform(scrollTo(), click());
                    onView(withText(targetContext().getString(R.string.profile_logout_confirm))).perform(click());
                    waitForView(R.id.openLoginButton);
                    onView(withId(R.id.openLoginButton)).perform(click());
                } else {
                    onView(withId(R.id.profileLoginActionButton)).perform(scrollTo(), click());
                }
                waitForView(R.id.loginButton);
                login(EMAIL, PASSWORD);
                if (viewExists(withId(R.id.homeBrandName))) {
                    onView(withId(R.id.navProfileItem)).perform(click());
                }
                onView(withId(R.id.profileLogoutButton)).perform(scrollTo(), click());
                onView(withText(targetContext().getString(R.string.profile_logout_confirm))).perform(click());
                waitForView(R.id.openLoginButton);
                onView(withId(R.id.openLoginButton)).perform(click());
                waitForView(R.id.loginButton);
                login(EMAIL, PASSWORD);
                assertTrue("Login should save a valid session",
                        com.coffeeshop.client.data.session.SessionManager.isLoggedIn(targetContext()));
                ignored.close();
                try (ActivityScenario<HomeActivity> home = ActivityScenario.launch(HomeActivity.class)) {
                    waitForView(R.id.homeBrandName);
                    assertViewDisplayed(R.id.homeBrandName);
                }
            } finally {
                capture("E2E-02");
            }
        }
    }

    @Test
    public void testE2E03_wrongPasswordShowsLoginError() {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            try {
                type(R.id.emailInput, EMAIL);
                type(R.id.passwordInput, "Wrong1234");
                onView(withId(R.id.loginButton)).perform(click());
                waitForView(R.id.passwordErrorText);
                waitForTextStartingWith(targetContext().getString(R.string.auth_credentials_invalid).replaceFirst("\\.$", ""));
                onView(withId(R.id.loginButton)).check(matches(isDisplayed()));
            } finally {
                capture("E2E-03");
            }
        }
    }

    @Test
    public void testZZE2E04_menuLoadsProducts() {
        try (ActivityScenario<HomeActivity> ignored = ActivityScenario.launch(HomeActivity.class)) {
            try {
                onView(withId(R.id.navMenuItem)).perform(click());
                waitForView(R.id.menuProductRows);
                waitForViewGroupChild(R.id.menuProductRows);
                onView(withId(R.id.menuProductRows)).check((view, no) ->
                        assertTrue("Menu should show at least one product", ((ViewGroup) view).getChildCount() > 0));
            } finally {
                capture("E2E-04");
            }
        }
    }

    @Test
    public void testZZE2E05_addMenuProductToCart() {
        try (ActivityScenario<HomeActivity> ignored = ActivityScenario.launch(HomeActivity.class)) {
            try {
                onView(withId(R.id.navMenuItem)).perform(click());
                waitForView(R.id.menuProductRows);
                waitForViewGroupChild(R.id.menuProductRows);
                onView(withId(R.id.menuProductRows)).perform(
                        androidx.test.espresso.contrib.RecyclerViewActions.actionOnItemAtPosition(0,
                                clickChildViewWithId(R.id.addDrinkButton)));
                String addPrefix = targetContext().getString(R.string.options_add_to_cart, "");
                waitForTextStartingWith(addPrefix);
                onView(withText(startsWith(addPrefix))).perform(click());
                waitForView(R.id.openCatalogList);
                onView(withId(R.id.openCatalogList)).perform(click());
                waitForView(R.id.cartRecyclerView);
                assertCartHasExactlyOneLine();
                assertCartSubtotalIsPositive();
            } finally {
                capture("E2E-05");
            }
        }
    }

    @Test
    public void testE2E06_checkoutCreatesSuccessfulOrder() throws Exception {
        Context context = targetContext();
        seedSingleSelectedCartLine(context);
        signInTestAccount();
        try (ActivityScenario<CartActivity> ignored = ActivityScenario.launch(CartActivity.class)) {
            try {
                waitForView(R.id.btnCheckout);
                onView(withId(R.id.btnCheckout)).perform(click());
                provideAddressIfRequired();
                scrollToPlaceOrderButton();
                onView(withId(R.id.btnPlaceOrder)).perform(click());
                waitForView(R.id.orderSuccessTitle);
                onView(withId(R.id.orderSuccessTitle)).check(matches(withText(R.string.order_success_title)));
            } finally {
                capture("E2E-06");
            }
        }
    }

    @Test
    public void testE2E07_latestOrderIsPending() {
        signInTestAccount();
        try (ActivityScenario<HomeActivity> ignored = ActivityScenario.launch(HomeActivity.class)) {
            try {
                onView(withId(R.id.navOrdersItem)).perform(click());
                waitForView(R.id.ordersRecyclerView);
                waitForFirstOrderStatus(R.id.ordersRecyclerView, targetContext().getString(R.string.order_status_pending));
                onView(withId(R.id.ordersRecyclerView)).check((view, no) -> {
                    RecyclerView list = (RecyclerView) view;
                    assertTrue("Orders list should contain an order", list.getAdapter() != null && list.getAdapter().getItemCount() > 0);
                    View first = list.getChildAt(0);
                    assertTrue("First order should be visible", first != null);
                    TextView status = first.findViewById(R.id.orderCardStatusChip);
                    assertEquals(targetContext().getString(R.string.order_status_pending), status.getText().toString());
                });
            } finally {
                capture("E2E-07");
            }
        }
    }

    @Test
    public void testE2E08_decrementAtOneShowsConfirmationAndKeepsItem() throws Exception {
        seedSingleSelectedCartLine(targetContext());
        try (ActivityScenario<CartActivity> ignored = ActivityScenario.launch(CartActivity.class)) {
            try {
                waitForView(R.id.cartRecyclerView);
                assertCartHasExactlyOneLine();
                onView(withId(R.id.btnCartMinus)).perform(click());
                waitForText(targetContext().getString(R.string.cart_confirm_remove_no));
                onView(withText(targetContext().getString(R.string.cart_confirm_remove_no))).perform(click());
                assertCartHasExactlyOneLine();
            } finally {
                capture("E2E-08");
            }
        }
    }

    @Test
    public void testE2E09_homeHidesRatingWhenNoReviews() {
        try (ActivityScenario<HomeActivity> ignored = ActivityScenario.launch(HomeActivity.class)) {
            try {
                waitForView(R.id.productsRecyclerView);
                waitForViewGroupChild(R.id.productsRecyclerView);
                onView(withId(R.id.productsRecyclerView)).perform(
                        androidx.test.espresso.contrib.RecyclerViewActions.actionOnItemAtPosition(0,
                                assertChildVisibility(R.id.drinkRating, View.GONE)));
            } finally {
                capture("E2E-09");
            }
        }
    }

    @Test
    public void testE2E10_doublePlaceOrderTapCreatesOneOrder() throws Exception {
        Context context = targetContext();
        seedSingleSelectedCartLine(context);
        signInTestAccount();
        int before = getTestAccountOrderCount();
        try (ActivityScenario<CartActivity> ignored = ActivityScenario.launch(CartActivity.class)) {
            try {
                waitForView(R.id.btnCheckout);
                onView(withId(R.id.btnCheckout)).perform(click());
                provideAddressIfRequired();
                scrollToPlaceOrderButton();
                onView(withId(R.id.btnPlaceOrder)).perform(clickTwice());
                waitForView(R.id.orderSuccessTitle);
                assertEquals("Two rapid place-order clicks should create one order", before + 1,
                        getTestAccountOrderCount());
            } finally {
                capture("E2E-10");
            }
        }
    }

    private static void login(String email, String password) {
        type(R.id.emailInput, email);
        type(R.id.passwordInput, password);
        onView(withId(R.id.loginButton)).perform(click());
    }

    private static void createTestAccountViaApi() throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(
                com.coffeeshop.client.BuildConfig.BASE_URL + "auth/register").openConnection();
        connection.setRequestMethod("POST");
        connection.setConnectTimeout((int) VIEW_TIMEOUT_MS);
        connection.setReadTimeout((int) VIEW_TIMEOUT_MS);
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        String body = "{\"name\":\"E2E Test User\",\"email\":\"" + EMAIL
                + "\",\"password\":\"" + PASSWORD + "\"}";
        try (OutputStream output = connection.getOutputStream()) {
            output.write(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        int responseCode = connection.getResponseCode();
        connection.disconnect();
        assertTrue("API test-account setup failed with HTTP " + responseCode,
                (responseCode >= 200 && responseCode < 300) || responseCode == 400);
    }

    private static int getTestAccountOrderCount() throws Exception {
        HttpURLConnection loginConnection = (HttpURLConnection) new URL(
                com.coffeeshop.client.BuildConfig.BASE_URL + "auth/login").openConnection();
        loginConnection.setRequestMethod("POST");
        loginConnection.setConnectTimeout((int) VIEW_TIMEOUT_MS);
        loginConnection.setReadTimeout((int) VIEW_TIMEOUT_MS);
        loginConnection.setDoOutput(true);
        loginConnection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        try (OutputStream output = loginConnection.getOutputStream()) {
            output.write(("{\"email\":\"" + EMAIL + "\",\"password\":\"" + PASSWORD + "\"}")
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        JSONObject login = new JSONObject(readResponse(loginConnection));
        loginConnection.disconnect();
        String token = login.getString("token");
        HttpURLConnection ordersConnection = (HttpURLConnection) new URL(
                com.coffeeshop.client.BuildConfig.BASE_URL + "orders/my").openConnection();
        ordersConnection.setRequestMethod("GET");
        ordersConnection.setConnectTimeout((int) VIEW_TIMEOUT_MS);
        ordersConnection.setReadTimeout((int) VIEW_TIMEOUT_MS);
        ordersConnection.setRequestProperty("Authorization", "Bearer " + token);
        JSONArray orders = new JSONArray(readResponse(ordersConnection));
        ordersConnection.disconnect();
        return orders.length();
    }

    private static String readResponse(HttpURLConnection connection) throws Exception {
        InputStream stream = connection.getResponseCode() < 400
                ? connection.getInputStream() : connection.getErrorStream();
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream,
                java.nio.charset.StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
        }
        return body.toString();
    }

    private static ViewAction clickTwice() {
        return new ViewAction() {
            @Override public Matcher<View> getConstraints() { return isDisplayed(); }
            @Override public String getDescription() { return "click the same button twice rapidly"; }
            @Override public void perform(UiController uiController, View view) {
                view.performClick();
                view.performClick();
                uiController.loopMainThreadUntilIdle();
            }
        };
    }

    private static ViewAction clickChildViewWithId(int childId) {
        return new ViewAction() {
            @Override public Matcher<View> getConstraints() {
                return Matchers.allOf(isDisplayed(), androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom(ViewGroup.class));
            }
            @Override public String getDescription() { return "Click child view with id " + childId; }
            @Override public void perform(UiController uiController, View view) {
                View child = view.findViewById(childId);
                assertTrue("Child view " + childId + " was not found", child != null);
                child.performClick();
                uiController.loopMainThreadUntilIdle();
            }
        };
    }

    private static ViewAction assertChildVisibility(int childId, int visibility) {
        return new ViewAction() {
            @Override public Matcher<View> getConstraints() {
                return Matchers.allOf(isDisplayed(),
                        androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom(ViewGroup.class));
            }
            @Override public String getDescription() { return "assert child visibility"; }
            @Override public void perform(UiController uiController, View view) {
                View child = view.findViewById(childId);
                assertTrue("Expected child view", child != null);
                assertEquals("Unexpected child visibility", visibility, child.getVisibility());
            }
        };
    }

    private static void signInTestAccount() {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            login(EMAIL, PASSWORD);
            waitForView(R.id.homeBrandName);
        }
    }

    private static void type(int viewId, String value) {
        onView(withId(viewId)).perform(replaceText(value), closeSoftKeyboard());
    }

    private static void provideAddressIfRequired() {
        final boolean[] enabled = new boolean[1];
        onView(withId(R.id.btnPlaceOrder)).check((view, no) -> enabled[0] = view.isEnabled());
        if (enabled[0]) return;

        onView(withId(R.id.checkoutAddressCard)).perform(click());
        Context context = targetContext();
        String receiverHint = context.getString(R.string.address_receiver);
        if (viewExists(withHint(receiverHint))) {
            typeHint(R.string.address_receiver, "E2E Recipient");
            typeHint(R.string.address_phone, "0912345678");
            typeHint(R.string.address_street, "1 E2E Street");
            typeHint(R.string.address_ward, "Ward 1");
            typeHint(R.string.address_district, "District 1");
            if (viewExists(withHint(context.getString(R.string.address_city)))) {
                typeHint(R.string.address_city, "Ho Chi Minh City");
            }
        } else {
            throw new AssertionError("Expected the address form when checkout has no selected address");
        }
        onView(withText(context.getString(R.string.address_confirm))).perform(click());
        onView(withId(R.id.btnPlaceOrder)).check(matches(isEnabled()));
    }

    private static void scrollToPlaceOrderButton() {
        onView(withId(R.id.btnPlaceOrder)).perform(scrollTo());
        waitForView(R.id.btnPlaceOrder);
        onView(withId(R.id.btnPlaceOrder)).check(matches(isDisplayed()));
    }

    private static void typeHint(int stringRes, String value) {
        onView(withHint(targetContext().getString(stringRes))).perform(replaceText(value), closeSoftKeyboard());
    }

    private static void seedSingleSelectedCartLine(Context context) throws Exception {
        if (!CatalogStore.isLoaded()) {
            CountDownLatch loaded = new CountDownLatch(1);
            boolean[] succeeded = new boolean[1];
            CatalogStore.load(context, new CatalogStore.LoadCallback() {
                @Override public void onLoaded() { succeeded[0] = true; loaded.countDown(); }
                @Override public void onError(String message) { loaded.countDown(); }
            });
            assertTrue("Catalog API did not respond within 15 seconds", loaded.await(VIEW_TIMEOUT_MS, TimeUnit.MILLISECONDS));
            assertTrue("Catalog API returned an error", succeeded[0]);
        }
        List<Product> products = ProductRepository.getProducts();
        assertTrue("No product available for checkout fixture", !products.isEmpty());
        Product product = products.get(0);
        CartRepository.clear(context);
        SelectedOptions options = OptionsConfig.forProduct(product).defaults(context);
        assertEquals(CartRepository.ChangeResult.OK, CartRepository.add(context, product, options, 1));
    }

    private static void assertCartHasExactlyOneLine() {
        onView(withId(R.id.cartRecyclerView)).check((view, no) -> {
            RecyclerView recycler = (RecyclerView) view;
            assertTrue("Cart adapter should be ready", recycler.getAdapter() != null);
            assertEquals("Cart should have exactly one line", 1, recycler.getAdapter().getItemCount());
        });
        waitForView(R.id.cartItemName);
    }

    private static void assertCartSubtotalIsPositive() {
        onView(withId(R.id.cartSubtotalText)).check((view, no) -> {
            String digits = ((TextView) view).getText().toString().replaceAll("\\D", "");
            assertTrue("Cart subtotal should be greater than zero", !digits.isEmpty() && Long.parseLong(digits) > 0);
        });
    }

    private static void waitForView(int viewId) {
        waitForMatcher(withId(viewId));
    }

    private static void waitForText(String text) {
        waitForMatcher(withText(text));
    }

    private static void waitForTextStartingWith(String prefix) {
        waitForMatcher(withText(startsWith(prefix)));
    }

    private static void waitForViewGroupChild(int viewId) {
        long end = SystemClock.uptimeMillis() + VIEW_TIMEOUT_MS;
        AssertionError last = null;
        while (SystemClock.uptimeMillis() < end) {
            try {
                onView(withId(viewId)).check((view, no) ->
                        assertTrue("Waiting for product row", ((ViewGroup) view).getChildCount() > 0));
                return;
            } catch (AssertionError error) {
                last = error;
                SystemClock.sleep(100);
            }
        }
        throw new AssertionError("Timed out waiting for product row", last);
    }

    private static void waitForFirstOrderStatus(int recyclerId, String statusText) {
        long end = SystemClock.uptimeMillis() + VIEW_TIMEOUT_MS;
        AssertionError last = null;
        while (SystemClock.uptimeMillis() < end) {
            try {
                onView(withId(recyclerId)).check((view, no) -> {
                    RecyclerView recycler = (RecyclerView) view;
                    assertTrue(recycler.getAdapter() != null && recycler.getAdapter().getItemCount() > 0);
                    View first = recycler.getChildAt(0);
                    assertTrue(first != null);
                    TextView chip = first.findViewById(R.id.orderCardStatusChip);
                    assertEquals(statusText, chip.getText().toString());
                });
                return;
            } catch (AssertionError error) {
                last = error;
                SystemClock.sleep(100);
            }
        }
        throw new AssertionError("Timed out waiting for newest order with status " + statusText, last);
    }

    private static void assertViewDisplayed(int viewId) {
        onView(withId(viewId)).check(matches(isDisplayed()));
    }

    private static void waitForMatcher(Matcher<View> matcher) {
        long end = SystemClock.uptimeMillis() + VIEW_TIMEOUT_MS;
        Throwable last = null;
        while (SystemClock.uptimeMillis() < end) {
            try {
                onView(matcher).check(matches(isDisplayed()));
                return;
            } catch (RuntimeException | AssertionError error) {
                last = error;
                SystemClock.sleep(100);
            }
        }
        throw new AssertionError("Timed out waiting for view matcher " + matcher, last);
    }

    private static boolean viewExists(Matcher<View> matcher) {
        try {
            onView(matcher).check(matches(withEffectiveVisibility(Visibility.VISIBLE)));
            return true;
        } catch (RuntimeException | AssertionError ignored) {
            return false;
        }
    }

    private static Context targetContext() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    private static void capture(String caseId) {
        try {
            UiAutomation automation = InstrumentationRegistry.getInstrumentation().getUiAutomation();
            runShell(automation, "mkdir -p " + SCREEN_DIR);
            runShell(automation, "screencap -p " + SCREEN_DIR + "/" + caseId + ".png");
        } catch (Exception ignored) {
            // Screenshot failure should not replace the actual test result.
        }
    }

    private static void runShell(UiAutomation automation, String command) throws Exception {
        ParcelFileDescriptor descriptor = automation.executeShellCommand(command);
        try (FileInputStream output = new FileInputStream(descriptor.getFileDescriptor())) {
            byte[] buffer = new byte[1024];
            while (output.read(buffer) != -1) { }
        } finally {
            descriptor.close();
        }
    }
}
