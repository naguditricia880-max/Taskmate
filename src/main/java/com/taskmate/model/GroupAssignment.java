package com.taskmate.model;

import java.time.LocalDate;

public final class GroupAssignment extends Assignment {
    private String groupName;
    private int groupSize;

    public GroupAssignment(String id, String title, String description, LocalDate deadline,
                           Course course, String groupName, int groupSize) {
        super(id, title, description, deadline, course);
        setGroupName(groupName);
        setGroupSize(groupSize);
    }

    public GroupAssignment(String id, String title, String description, LocalDate deadline,
                           AssignmentStatus status, Course course, String groupName, int groupSize) {
        super(id, title, description, deadline, status, course);
        setGroupName(groupName);
        setGroupSize(groupSize);
    }

    public String getGroupName() {
        return groupName;
    }

    public int getGroupSize() {
        return groupSize;
    }

    public void updateGroupName(String groupName) {
        setGroupName(groupName);
    }

    public void updateGroupSize(int groupSize) {
        setGroupSize(groupSize);
    }

    private void setGroupName(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Group name must not be empty.");
        }
        groupName = value.trim();
    }

    private void setGroupSize(int value) {
        if (value < 1) {
            throw new IllegalArgumentException("Group size must be greater than zero.");
        }
        groupSize = value;
    }

    @Override
    public String displayDetails() {
        return "Group Assignment [" + getId() + "]\n"
                + "Title: " + getTitle() + "\n"
                + "Description: " + getDescription() + "\n"
                + "Course: " + getCourse() + "\n"
                + "Deadline: " + getDeadline() + "\n"
                + "Status: " + getStatus() + "\n"
                + "Group: " + groupName + " (" + groupSize + " members)";
    }
}
