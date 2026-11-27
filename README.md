# Crop Recommendation System
Rule-based crop recommender (soil, season, rainfall, temperature, water availability) in C, Java and HTML.

- data/crops.csv    crop knowledge base (20 crops)
- c/crop.c          command-line version with input validation
- java/Server.java  backend: scoring API + web server
- web/index.html    interactive frontend with explanations
- db/schema.sql     optional MySQL version of the data

## Run
C:   cd c && gcc crop.c -o crop && ./crop loamy kharif 800 28 medium
Web: javac java/Server.java && java -cp java Server   (open http://localhost:8080)

Scoring (100): soil 35, season 25, rainfall 20 (10 if within 25%), temperature 10 (5 if within 5 C), water 10 (5 if adjacent).
Inputs: soil = loamy|clay|sandy|black|red, season = kharif|rabi, rain in mm (0-5000), temp in C (-10 to 50), water = low|medium|high.
