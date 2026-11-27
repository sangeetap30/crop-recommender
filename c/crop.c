/* Crop recommender - C command-line version
   Build: gcc crop.c -o crop
   Run:   ./crop <soil> <season> <rain_mm> <temp_C> <water>   e.g. ./crop loamy kharif 800 28 medium */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

typedef struct { char name[32], soils[64], seasons[64], water[16]; int rmin, rmax, tmin, tmax, score; int ok[5]; } Crop;

static int in_list(const char *list, const char *v) { return strstr(list, v) != NULL; }
static int level(const char *w) { return !strcmp(w,"low") ? 0 : !strcmp(w,"medium") ? 1 : 2; }

/* ok[]: 0 soil, 1 season, 2 rain, 3 temp, 4 water */
static void score(Crop *c, const char *soil, const char *season, int rain, int temp, const char *water) {
    int d = abs(level(c->water) - level(water));
    c->score = 0;
    c->ok[0] = in_list(c->soils, soil);
    c->ok[1] = in_list(c->seasons, "annual") || in_list(c->seasons, season);
    c->ok[2] = rain >= c->rmin && rain <= c->rmax;
    c->ok[3] = temp >= c->tmin && temp <= c->tmax;
    c->ok[4] = d == 0;
    if (c->ok[0]) c->score += 35;
    if (c->ok[1]) c->score += 25;
    if (c->ok[2]) c->score += 20; else if (rain >= c->rmin * 0.75 && rain <= c->rmax * 1.25) c->score += 10;
    if (c->ok[3]) c->score += 10; else if (temp >= c->tmin - 5 && temp <= c->tmax + 5) c->score += 5;
    c->score += d == 0 ? 10 : d == 1 ? 5 : 0;
}

static int cmp(const void *a, const void *b) { return ((const Crop*)b)->score - ((const Crop*)a)->score; }

static int parse_int(const char *s, int lo, int hi, int *out) {
    char *end; long v = strtol(s, &end, 10);
    if (*s == '\0' || *end != '\0' || v < lo || v > hi) return 0;
    *out = (int)v; return 1;
}

int main(int argc, char **argv) {
    const char *soils = "loamy clay sandy black red", *seasons = "kharif rabi", *waters = "low medium high";
    int rain, temp;
    if (argc != 6) { printf("Usage: %s <soil> <season> <rain_mm> <temp_C> <water>\n", argv[0]); return 1; }
    if (!in_list(soils, argv[1]))   { printf("Error: soil must be one of: %s\n", soils); return 1; }
    if (!in_list(seasons, argv[2])) { printf("Error: season must be one of: %s\n", seasons); return 1; }
    if (!parse_int(argv[3], 0, 5000, &rain)) { printf("Error: rainfall must be 0-5000 mm\n"); return 1; }
    if (!parse_int(argv[4], -10, 50, &temp)) { printf("Error: temperature must be -10 to 50 C\n"); return 1; }
    if (!in_list(waters, argv[5])) { printf("Error: water must be one of: %s\n", waters); return 1; }

    FILE *f = fopen("../data/crops.csv", "r");
    if (!f) { perror("crops.csv"); return 1; }
    Crop crops[100]; int n = 0; char line[256];
    if (!fgets(line, sizeof line, f)) { fclose(f); return 1; }       /* skip header */
    while (n < 100 && fgets(line, sizeof line, f)) {
        Crop *c = &crops[n];
        if (sscanf(line, "%31[^,],%63[^,],%63[^,],%d,%d,%d,%d,%15s",
                   c->name, c->soils, c->seasons, &c->rmin, &c->rmax, &c->tmin, &c->tmax, c->water) == 8) {
            score(c, argv[1], argv[2], rain, temp, argv[5]);
            n++;
        }
    }
    fclose(f);
    qsort(crops, n, sizeof(Crop), cmp);
    printf("%-3s %-10s %-6s  Soil Season Rain Temp Water\n", "#", "Crop", "Match");
    for (int i = 0; i < 5 && i < n; i++) {
        Crop *c = &crops[i];
        printf("%-3d %-10s %3d%%    %-4s %-6s %-4s %-4s %-4s\n", i + 1, c->name, c->score,
               c->ok[0] ? "yes" : "no", c->ok[1] ? "yes" : "no", c->ok[2] ? "yes" : "no",
               c->ok[3] ? "yes" : "no", c->ok[4] ? "yes" : "no");
    }
    return 0;
}
