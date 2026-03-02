package org.example;

public class DatabaseFailureException extends Exception{

    public DatabaseFailureException(String message){
        super("Database Failed!" + message);
    }
}
