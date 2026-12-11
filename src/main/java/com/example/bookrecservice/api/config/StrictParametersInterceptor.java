package com.example.bookrecservice.api.config;

import com.example.bookrecservice.api.dto.ParameterError;
import com.example.bookrecservice.api.service.InvalidRequestException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Rejects a query parameter that the endpoint does not know and a parameter that is given twice. Without this a typo
 * in a name (`?minage=30`) would silently turn into a request without a filter.
 */
public class StrictParametersInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {

        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        Set<String> knownNames = knownNames(handlerMethod);

        List<ParameterError> errors = new ArrayList<>();

        for (Map.Entry<String, String[]> parameter : request.getParameterMap().entrySet()) {

            if (!knownNames.contains(parameter.getKey())) {
                errors.add(new ParameterError(parameter.getKey(), "unknown parameter"));
            } else if (parameter.getValue().length > 1) {
                errors.add(new ParameterError(parameter.getKey(), "duplicate parameter"));
            }

        }

        if (!errors.isEmpty()) {
            throw new InvalidRequestException(errors);
        }

        return true;

    }

    // the names are the components of the record that holds the query parameters and the @RequestParam names
    private static Set<String> knownNames(HandlerMethod handlerMethod) {

        Set<String> names = new HashSet<>();

        for (MethodParameter parameter : handlerMethod.getMethodParameters()) {

            RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);

            if (requestParam != null) {
                names.add(requestParam.name().isEmpty() ? parameter.getParameterName() : requestParam.name());
            } else if (parameter.getParameterType().isRecord() && !parameter.hasParameterAnnotation(RequestBody.class)) {
                for (RecordComponent component : parameter.getParameterType().getRecordComponents()) {
                    names.add(component.getName());
                }
            }

        }

        return names;

    }

}
