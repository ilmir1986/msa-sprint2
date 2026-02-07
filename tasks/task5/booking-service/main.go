package main

import (
	"fmt"
	"log"
	"net/http"
	"os"
)

func main() {
	version := os.Getenv("SERVICE_VERSION")
	if version == "" {
		version = "v1"
	}

	enableFeatureX := os.Getenv("ENABLE_FEATURE_X") == "true"

    http.HandleFunc("/ping", func(w http.ResponseWriter, r *http.Request) {
        if os.Getenv("SIMULATE_ERROR") == "true" {
            http.Error(w, "Internal Server Error", 500)
            return
        }
        fmt.Fprintf(w, "pong-%s", version)
    })

	if enableFeatureX {
		http.HandleFunc("/feature", func(w http.ResponseWriter, r *http.Request) {
			fmt.Fprintf(w, "Feature X is enabled in %s!", version)
		})
	}

	http.HandleFunc("/health", func(w http.ResponseWriter, r *http.Request) {
		fmt.Fprintf(w, "ok")
	})
	http.HandleFunc("/ready", func(w http.ResponseWriter, r *http.Request) {
		fmt.Fprintf(w, "ready")
	})

    http.HandleFunc("/errping", func(w http.ResponseWriter, r *http.Request) {
        if os.Getenv("SIMULATE_ERROR") == "true" {
            http.Error(w, "Internal Server Error", 500)
            return
        }
    })

	log.Printf("Server running on :8080 (version: %s, feature: %t)", version, enableFeatureX)
	log.Fatal(http.ListenAndServe(":8080", nil))
}