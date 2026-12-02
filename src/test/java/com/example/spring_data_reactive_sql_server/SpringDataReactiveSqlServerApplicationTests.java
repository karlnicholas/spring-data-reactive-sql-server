package com.example.spring_data_reactive_sql_server;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureWebTestClient
class SpringDataReactiveSqlServerApplicationTests {

	@Autowired
	private WebTestClient client;

	@Test
	void contextLoads() {
	}

	@Test
	void listsTheRowsCreatedByFlyway() {
		client.get()
			.uri("/api/demodatareactive")
			.exchange()
			.expectStatus().isOk()
			.expectBodyList(DemoData.class)
			.value(rows -> assertThat(rows)
				.extracting(DemoData::message)
				.contains("Spring WebFlux read this row through the mssqllib R2DBC driver."));
	}

	@Test
	void createsReadsUpdatesAndDeletesARow() {
		String message = "round-trip-" + UUID.randomUUID();
		DemoData created = client.post()
			.uri("/api/demodatareactive")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue(new DemoDataRequest(message))
			.exchange()
			.expectStatus().isCreated()
			.expectBody(DemoData.class)
			.returnResult()
			.getResponseBody();

		assertThat(created).isNotNull();
		assertThat(created.id()).isPositive();
		assertThat(created.message()).isEqualTo(message);

		try {
			client.get()
				.uri("/api/demodatareactive/{id}", created.id())
				.exchange()
				.expectStatus().isOk()
				.expectBody(DemoData.class)
				.isEqualTo(created);

			client.get()
				.uri("/api/demodatareactive")
				.exchange()
				.expectStatus().isOk()
				.expectBodyList(DemoData.class)
				.value(rows -> assertThat(rows).contains(created));

			String updated = message + "-updated";
			client.put()
				.uri("/api/demodatareactive/{id}", created.id())
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new DemoDataRequest(updated))
				.exchange()
				.expectStatus().isOk()
				.expectBody(DemoData.class)
				.isEqualTo(new DemoData(created.id(), updated));

			client.delete()
				.uri("/api/demodatareactive/{id}", created.id())
				.exchange()
				.expectStatus().isNoContent();

			client.get()
				.uri("/api/demodatareactive/{id}", created.id())
				.exchange()
				.expectStatus().isNotFound();
		}
		catch (AssertionError | RuntimeException failure) {
			client.delete().uri("/api/demodatareactive/{id}", created.id()).exchange();
			throw failure;
		}
	}

	@Test
	void missingRowIsNotFound() {
		client.get()
			.uri("/api/demodatareactive/{id}", Integer.MAX_VALUE)
			.exchange()
			.expectStatus().isNotFound();

		client.put()
			.uri("/api/demodatareactive/{id}", Integer.MAX_VALUE)
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue(new DemoDataRequest("missing"))
			.exchange()
			.expectStatus().isNotFound();

		client.delete()
			.uri("/api/demodatareactive/{id}", Integer.MAX_VALUE)
			.exchange()
			.expectStatus().isNotFound();
	}

	@Test
	void rejectsABlankOrTooLongMessage() {
		client.post()
			.uri("/api/demodatareactive")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue(new DemoDataRequest(" "))
			.exchange()
			.expectStatus().isBadRequest();

		client.post()
			.uri("/api/demodatareactive")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue(new DemoDataRequest("x".repeat(201)))
			.exchange()
			.expectStatus().isBadRequest();
	}

	@Test
	void exposesActuatorHealthAndDiagnostics() {
		client.get()
			.uri("/actuator/health")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.status").isEqualTo("UP");

		client.get()
			.uri("/diagnostics/db")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.authMode").isEqualTo("SqlPassword")
			.jsonPath("$.principal").isEqualTo("demodatareactiveuser")
			.jsonPath("$.databaseName").isEqualTo("demodatareactive")
			.jsonPath("$.spid").isNumber();

		client.get()
			.uri("/diagnostics/pool")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.pooled").isEqualTo(true)
			.jsonPath("$.maxAllocatedSize").isEqualTo(4);
	}

}
