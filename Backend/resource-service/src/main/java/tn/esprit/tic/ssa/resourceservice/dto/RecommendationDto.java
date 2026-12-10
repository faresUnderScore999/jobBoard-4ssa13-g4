package tn.esprit.tic.ssa.resourceservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.esprit.tic.ssa.resourceservice.model.Resource;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationDto {

    private Resource resource;
    private int score;
    private List<String> reasons;
}