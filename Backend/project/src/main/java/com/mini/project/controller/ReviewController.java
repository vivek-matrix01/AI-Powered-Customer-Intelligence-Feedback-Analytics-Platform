package com.mini.project.controller;

import com.mini.project.dto.ReviewRequest;
import com.mini.project.dto.ReviewView;
import com.mini.project.entity.User;
import com.mini.project.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService reviewService;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ReviewView submitReview(@Valid @RequestBody ReviewRequest request, Authentication authentication) {
        return reviewService.submitReview(request, (User) authentication.getPrincipal());
    }

    @GetMapping("/user")
    public List<ReviewView> getReviewsByUser(Authentication authentication) {
        User actor = (User) authentication.getPrincipal();
        return reviewService.getReviewsByUser(actor.getId());
    }

    @GetMapping("/{id}")
    public ReviewView getReview(@PathVariable Long id, Authentication authentication) {
        User actor = (User) authentication.getPrincipal();
        return reviewService.getReview(id, actor.getId());
    }
}
