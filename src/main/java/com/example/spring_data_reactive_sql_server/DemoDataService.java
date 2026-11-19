package com.example.spring_data_reactive_sql_server;

import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class DemoDataService {

	private final DatabaseClient databaseClient;

	public DemoDataService(DatabaseClient databaseClient) {
		this.databaseClient = databaseClient;
	}

	public Flux<DemoData> list() {
		return databaseClient.sql("""
				SELECT id, message
				FROM dbo.demodatareactive
				ORDER BY id
				""")
			.map(DemoDataService::toDemoData)
			.all();
	}

	public Mono<DemoData> findById(int id) {
		return databaseClient.sql("""
				SELECT id, message
				FROM dbo.demodatareactive
				WHERE id = :id
				""")
			.bind("id", id)
			.map(DemoDataService::toDemoData)
			.one();
	}

	public Mono<DemoData> create(String message) {
		// This driver rejects Statement.returnGeneratedValues. OUTPUT INSERTED is the supported way to read the new key.
		return databaseClient.sql("""
				INSERT INTO dbo.demodatareactive (message)
				OUTPUT INSERTED.id, INSERTED.message
				VALUES (:message)
				""")
			.bind("message", message)
			.map(DemoDataService::toDemoData)
			.one();
	}

	public Mono<DemoData> update(int id, String message) {
		return databaseClient.sql("""
				UPDATE dbo.demodatareactive
				SET message = :message
				WHERE id = :id
				""")
			.bind("id", id)
			.bind("message", message)
			.fetch()
			.rowsUpdated()
			.filter(count -> count > 0)
			.map(count -> new DemoData(id, message));
	}

	public Mono<Boolean> delete(int id) {
		return databaseClient.sql("""
				DELETE FROM dbo.demodatareactive
				WHERE id = :id
				""")
			.bind("id", id)
			.fetch()
			.rowsUpdated()
			.map(count -> count > 0);
	}

	private static DemoData toDemoData(Readable row) {
		Integer id = row.get("id", Integer.class);
		return new DemoData(id, row.get("message", String.class));
	}

}
