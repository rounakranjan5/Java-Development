package com.example.PaymentService.service;

import com.example.PaymentService.Model.Course;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CourseCatalogService {


    private final List<Course> courses=List.of(

            new Course("java","Java zero to hero","Master Java from 0 Knowledge to advance knowledge",100),

            new Course("spring-boot","SpringBoot Production Ready","Master SpringBoot from 0 Knowledge to Production Level",128700),

            new Course("java-spring","Java and SpringBoot Combo Bundle","Master Java and Springboot from 0 Knowledge to advance knowledge and bild production ready advance systems",179900)

    );

    public List<Course> findAll(){
        return courses;
    }

    public Course findById(String id){
        return courses.stream().filter(c->c.id().equals(id)).findFirst().orElseThrow(()-> new IllegalArgumentException("Invalid course id: "+id));
    }

}
