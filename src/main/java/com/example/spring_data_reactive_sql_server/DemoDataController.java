package com.example.spring_data_reactive_sql_server;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping(path = "/api/demodatareactive", produces = MediaType.APPLICATION_JSON_VALUE)
public class DemoDataController {

	private final DemoDataService demoDataService;

	public DemoDataController(DemoDataService demoDataService) {
		this.demoDataService = demoDataService;
	}

	@GetMapping
	public Flux<DemoData> list() {
		return demoDataService.list();
	}

	@GetMapping("/{id}")
	public Mono<DemoData> findById(@PathVariable int id) {
		return demoDataService.findById(id)
			.switchIfEmpty(missing(id));
	}

	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public Mono<DemoData> create(@Valid @RequestBody DemoDataRequest request) {
		return demoDataService.create(request.message());
	}

	@PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
	public Mono<DemoData> update(@PathVariable int id, @Valid @RequestBody DemoDataRequest request) {
		return demoDataService.update(id, request.message())
			.switchIfEmpty(missing(id));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public Mono<Void> delete(@PathVariable int id) {
		return demoDataService.delete(id)
			.flatMap(deleted -> deleted
				? Mono.empty()
				: Mono.error(missingRow(id)));
	}

	private static <T> Mono<T> missing(int id) {
		return Mono.error(missingRow(id));
	}

	private static ResponseStatusException missingRow(int id) {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "No demodatareactive row with id " + id);
	}

}
