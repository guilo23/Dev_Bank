package com.bia.dev_bank.controller;

import com.bia.dev_bank.config.SecurityConfig;
import com.bia.dev_bank.dto.costumer.CustomerUpdate;
import com.bia.dev_bank.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bia/customer")
@Tag(name = "Customer", description = "Endpoints for managing customers")
@SecurityRequirement(name = SecurityConfig.SECURITY)
public class CustomerController {

  @Autowired private CustomerService customerService;

  @Operation(summary = "customerByID", description = "Retrieves customer details by customer ID")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Customer found"),
    @ApiResponse(responseCode = "404", description = "Customer not found", content = @Content)
  })
  @PreAuthorize("@access.customer(#customerId)")
  @GetMapping("/{customerId}")
  public ResponseEntity customerById(@PathVariable Long customerId) {
    var customer = customerService.getCostumerById(customerId);
    return ResponseEntity.ok().body(customer);
  }

  @Operation(summary = "customerUpdate", description = "Updates customer details by customer ID")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Customer updated successfully"),
    @ApiResponse(
        responseCode = "401",
        description = "Unauthorized - Invalid or missing authentication token"),
    @ApiResponse(
        responseCode = "403",
        description = "Forbidden - The user does not have permission to access this resource"),
    @ApiResponse(responseCode = "404", description = "Customer not found", content = @Content)
  })
  @PreAuthorize("@access.customer(#customerId)")
  @PutMapping("/{customerId}")
  public ResponseEntity customerUpdate(
      @PathVariable Long customerId, @RequestBody @Valid CustomerUpdate request) {
    var updated = customerService.customerUpdate(customerId, request);
    return ResponseEntity.ok().body(updated);
  }

  @Operation(summary = "customerDelete", description = "Deletes a customer by ID")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Customer deleted successfully"),
    @ApiResponse(
        responseCode = "401",
        description = "Unauthorized - Invalid or missing authentication token"),
    @ApiResponse(
        responseCode = "403",
        description = "Forbidden - The user does not have permission to access this resource"),
    @ApiResponse(responseCode = "404", description = "Customer not found", content = @Content)
  })
  @PreAuthorize("@access.customer(#customerId)")
  @DeleteMapping("/{customerId}")
  public ResponseEntity customerDelete(@PathVariable Long customerId) {
    customerService.customerDelete(customerId);
    return ResponseEntity.noContent().build();
  }
}
