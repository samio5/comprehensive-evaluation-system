package com.sam.evaluation.dto;

/**
 * A class as shown in the admin class list, with its major name and number of students
 * (students and class representatives).
 */
public record ClassView(Long id, String name, Long majorId, String majorName, Integer gradeYear,
                        long studentCount) {
}
