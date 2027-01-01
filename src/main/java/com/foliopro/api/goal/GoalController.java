package com.foliopro.api.goal;

import com.foliopro.api.goal.GoalDtos.GoalRequest;
import com.foliopro.api.goal.GoalDtos.GoalResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users/{userId}/goals")
@Validated
@Tag(name = "Goals", description = "What a user saves for, such as a house, and the holdings that count for it.")
public class GoalController {
    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @Operation(summary = "List goals", description = "All of the user's goals of both countries, the soonest first.")
    @GetMapping
    public List<GoalResponse> listGoals(@PathVariable @Positive Long userId) {
        return goalService.listGoals(userId);
    }

    @Operation(summary = "Add a goal",
            description = "links are the stocks and ETFs (by symbol) and mutual funds (by scheme code, India only) that "
                    + "count for it. 409 when one of them already counts for another goal of the user.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GoalResponse createGoal(@PathVariable @Positive Long userId, @Valid @RequestBody GoalRequest request) {
        return goalService.createGoal(userId, request);
    }

    @Operation(summary = "Change a goal", description = "Replaces its values and links; the country cannot change.")
    @PutMapping("/{id}")
    public GoalResponse updateGoal(@PathVariable @Positive Long userId, @PathVariable @Positive Long id,
                                   @Valid @RequestBody GoalRequest request) {
        return goalService.updateGoal(userId, id, request);
    }

    @Operation(summary = "Delete a goal", description = "The holdings stay.")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGoal(@PathVariable @Positive Long userId, @PathVariable @Positive Long id) {
        goalService.deleteGoal(userId, id);
    }
}
