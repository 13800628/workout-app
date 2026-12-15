package com.workout.service;

// どこにも使われていない
public record CreateWorkoutCommand(String name, Integer reps, Integer sets, Integer weights, Long userId) {
}
