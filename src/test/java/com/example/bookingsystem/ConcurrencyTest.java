package com.example.bookingsystem;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class ConcurrencyTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** Runs every request on its own thread, all released at the same moment. */
    private List<Integer> fireTogether(String token, List<String> bodies) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(bodies.size());
        CountDownLatch ready = new CountDownLatch(bodies.size());
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (String body : bodies) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return authPost(token, "/api/bookings", body).andReturn().getResponse().getStatus();
                }));
            }
            ready.await();
            go.countDown();

            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get(60, TimeUnit.SECONDS));
            }
            return statuses;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void onlyOneOfManySimultaneousBookingsForTheSameSlotWins() throws Exception {
        String token = registerAndLogin("Race Org");
        long resourceId = createResource(token, "Race Room");
        long customerId = createCustomer(token);
        Instant start = Instant.now().plus(10, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);
        String body = bookingJson(resourceId, customerId, start, start.plus(1, ChronoUnit.HOURS));

        List<Integer> statuses = fireTogether(token, java.util.Collections.nCopies(16, body));

        assertThat(statuses.stream().filter(status -> status == 201).count()).isEqualTo(1);
        assertThat(statuses.stream().filter(status -> status == 409).count()).isEqualTo(15);
        Integer stored = jdbcTemplate.queryForObject(
                "select count(*) from booking where resource_id = ?", Integer.class, resourceId);
        assertThat(stored).isEqualTo(1);
    }

    @Test
    void simultaneousBookingsForDifferentSlotsAllSucceed() throws Exception {
        String token = registerAndLogin("Parallel Org");
        long resourceId = createResource(token, "Parallel Room");
        long customerId = createCustomer(token);
        Instant first = Instant.now().plus(12, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);

        List<String> bodies = new ArrayList<>();
        for (int hour = 0; hour < 8; hour++) {
            Instant start = first.plus(hour, ChronoUnit.HOURS);
            bodies.add(bookingJson(resourceId, customerId, start, start.plus(1, ChronoUnit.HOURS)));
        }

        List<Integer> statuses = fireTogether(token, bodies);

        assertThat(statuses).containsOnly(201);
        Integer stored = jdbcTemplate.queryForObject(
                "select count(*) from booking where resource_id = ?", Integer.class, resourceId);
        assertThat(stored).isEqualTo(8);
    }
}