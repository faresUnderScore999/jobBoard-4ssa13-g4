package tn.esprit.tic.ssa.resourceservice.dto;

import lombok.Data;
import java.util.List;

@Data
public class CourseDto {

    private Long id;
    private String title;
    private String category;
    private String level;
    private int ageMin;
    private int ageMax;
    private List<Long> resourceIds;
}