package com.example.cours_service.service;

import com.example.cours_service.dto.CourseRequest;
import com.example.cours_service.dto.CourseResponse;
import java.util.List;

public interface CourseService {

    List<CourseResponse> findAll();

    CourseResponse findById(Long id);

    CourseResponse create(CourseRequest request);

    CourseResponse update(Long id, CourseRequest request);

    void delete(Long id);
}
