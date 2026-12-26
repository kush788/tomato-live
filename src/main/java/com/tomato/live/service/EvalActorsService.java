package com.tomato.live.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tomato.live.dto.EvalActorsRequest;
import com.tomato.live.dto.EvalActorsResponse;
import com.tomato.live.entity.AppUser;
import com.tomato.live.entity.Customer;
import com.tomato.live.entity.Restaurant;
import com.tomato.live.entity.Rider;
import com.tomato.live.repository.AppUserRepository;
import com.tomato.live.repository.CustomerRepository;
import com.tomato.live.repository.RestaurantRepository;
import com.tomato.live.repository.RiderRepository;

@Service
public class EvalActorsService {

    private final AppUserRepository appUserRepository;
    private final CustomerRepository customerRepository;
    private final RestaurantRepository restaurantRepository;
    private final RiderRepository riderRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${eval.enabled:false}")
    private boolean evalEnabled;

    public EvalActorsService(
            AppUserRepository appUserRepository,
            CustomerRepository customerRepository,
            RestaurantRepository restaurantRepository,
            RiderRepository riderRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.appUserRepository = appUserRepository;
        this.customerRepository = customerRepository;
        this.restaurantRepository = restaurantRepository;
        this.riderRepository = riderRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public EvalActorsResponse createActors(EvalActorsRequest request) {

        if (!evalEnabled) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Evaluation endpoint is disabled"
            );
        }

        int total = request.riders()
                + request.restaurants()
                + request.customers();

        if (total > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Maximum 500 actors can be created per request"
            );
        }

        List<EvalActorsResponse.Actor> customers = new ArrayList<>();
        List<EvalActorsResponse.Actor> restaurants = new ArrayList<>();
        List<EvalActorsResponse.RiderActor> riders = new ArrayList<>();

        for (int i = 0; i < request.customers(); i++) {
            UUID actorId = UUID.randomUUID();
            String phone = generatePhone();

            Customer customer = new Customer(
                    actorId,
                    "Eval Customer " + (i + 1),
                    phone
            );

            customerRepository.save(customer);

            AppUser user = createUser(actorId, "CUSTOMER", phone);

            customers.add(new EvalActorsResponse.Actor(
                    actorId,
                    jwtService.generateToken(user.getId(), "CUSTOMER")
            ));
        }

        for (int i = 0; i < request.restaurants(); i++) {
            UUID actorId = UUID.randomUUID();
            String phone = generatePhone();

            Restaurant restaurant = new Restaurant(
                    actorId,
                    "Eval Restaurant " + (i + 1),
                    request.near().lat(),
                    request.near().lng()
            );

            restaurantRepository.save(restaurant);

            AppUser user = createUser(actorId, "RESTAURANT", phone);

            restaurants.add(new EvalActorsResponse.Actor(
                    actorId,
                    jwtService.generateToken(user.getId(), "RESTAURANT")
            ));
        }

        for (int i = 0; i < request.riders(); i++) {
            UUID actorId = UUID.randomUUID();
            String phone = generatePhone();

            Rider rider = new Rider(
                    actorId,
                    "Eval Rider " + (i + 1),
                    phone,
                    request.rider_capacity()
            );

            riderRepository.save(rider);

            AppUser user = createUser(actorId, "RIDER", phone);

            riders.add(new EvalActorsResponse.RiderActor(
                    actorId,
                    jwtService.generateToken(user.getId(), "RIDER"),
                    request.rider_capacity()
            ));
        }

        return new EvalActorsResponse(customers, restaurants, riders);
    }

    private AppUser createUser(UUID actorId, String role, String phone) {

        AppUser user = new AppUser(
                UUID.randomUUID(),
                actorId,
                role,
                phone,
                passwordEncoder.encode(UUID.randomUUID().toString())
        );

        return appUserRepository.save(user);
    }

    private String generatePhone() {
        return "9" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);
    }
}