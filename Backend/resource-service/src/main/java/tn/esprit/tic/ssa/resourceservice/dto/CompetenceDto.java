package tn.esprit.tic.ssa.resourceservice.dto;

import lombok.Data;

@Data
public class CompetenceDto {

    private Long id;
    private Long childId;
    private String name;
    private int mastery;
}