package tn.esprit.tic.ssa.resourceservice.dto;

import lombok.Data;

@Data
public class CourseAssignmentDto {

    private Long id;
    private Long courseId;
    private Long childId;
    private String status;
    private int progress;
}