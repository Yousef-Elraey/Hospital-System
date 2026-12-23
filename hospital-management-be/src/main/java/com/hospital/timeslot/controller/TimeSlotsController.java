package com.hospital.timeslot.controller;

import com.hospital.common.dto.PageResponse;

import com.hospital.timeslot.dto.request.CreateTimeSlotsRequest;
import com.hospital.timeslot.dto.request.GenerateTimeSlotsRequest;
import com.hospital.timeslot.dto.request.SearchTimeSlotsRequest;
import com.hospital.timeslot.dto.request.UpdateTimeSlotsRequest;
import com.hospital.timeslot.dto.response.CreateTimeSlotsResponse;
import com.hospital.timeslot.dto.response.GenerateTimeSlotsResponse;
import com.hospital.timeslot.dto.response.GetTimeSlotsResponse;
import com.hospital.timeslot.dto.response.SearchTimeSlotsResponse;
import com.hospital.timeslot.dto.response.UpdateTimeSlotsResponse;
import com.hospital.timeslot.service.TimeSlotsService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/time-slots")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
public class TimeSlotsController {
    private final TimeSlotsService timeSlotsService;

    @PostMapping("/search")
    public ResponseEntity<PageResponse<GetTimeSlotsResponse>> searchTimeSlots(@ParameterObject SearchTimeSlotsRequest searchTimeSlotsRequest,
                                                                              @RequestParam(defaultValue = "0")int page,
                                                                              @RequestParam(defaultValue = "10")int size,
                                                                              @RequestParam(defaultValue = "id") String sortBy,
                                                                              @RequestParam(defaultValue = "asc") String direction){
        return new ResponseEntity<>(timeSlotsService.searchTimeSlots(searchTimeSlotsRequest,page,size,sortBy,direction), HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<GetTimeSlotsResponse> getTimeSlotsById(@PathVariable Long id) {
        return new ResponseEntity<>(timeSlotsService.getTimeSlotsById(id), HttpStatus.OK);
    }

    @PostMapping("/time-slots")
    public ResponseEntity<CreateTimeSlotsResponse> createTimeSlots(@Valid @RequestBody CreateTimeSlotsRequest createTimeSlotsRequest) {

        return new ResponseEntity<>(timeSlotsService.createTimeSlots(createTimeSlotsRequest), HttpStatus.CREATED);

    }

    @PutMapping("/update")
    public ResponseEntity<UpdateTimeSlotsResponse> updateTimeSlots(@Valid @RequestBody UpdateTimeSlotsRequest updateTimeSlotsRequest) {
        return new ResponseEntity<>(timeSlotsService.updateTimeSlots(updateTimeSlotsRequest), HttpStatus.OK);

    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteTimeSlots(@PathVariable Long id) {
        timeSlotsService.deleteTimeSlots(id);
        return new ResponseEntity<>("Appointment is deleted", HttpStatus.NO_CONTENT);
    }

    @PostMapping("/generate")
    public ResponseEntity<GenerateTimeSlotsResponse> generateTimeSlots(@Valid @RequestBody GenerateTimeSlotsRequest request) {
        return new ResponseEntity<>(timeSlotsService.generateTimeSlots(request), HttpStatus.CREATED);
    }

    @GetMapping("/available/{doctorId}")
    public ResponseEntity<List<GetTimeSlotsResponse>> getAvailableTimeSlots(
            @PathVariable Long doctorId,
            @RequestParam(required = false) Long includeSlotId) {
        return new ResponseEntity<>(timeSlotsService.getAvailableTimeSlots(doctorId, includeSlotId), HttpStatus.OK);
    }


}

