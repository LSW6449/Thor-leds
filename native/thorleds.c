/*
 * Écrit les couleurs de l'application dans les deux puces HTR3212 des joysticks (4 LED RVB chacune).
 *
 * Lancé avec les droits système par PServerBinder, car /dev/i2c-* est interdit aux applications.
 * Il ne reçoit que des couleurs : bus, adresse et registres sont fixes, et les noms des puces sont
 * vérifiés avant toute écriture. Seule l'application (uid en argument) peut s'y connecter.
 * Il s'arrête dès que la connexion se ferme.
 *
 * Messages : 'F' + 24 octets = image ; 'W' + 24 octets = réveil des puces puis image ;
 *            'S' + 24 octets ignorés = ne plus rien écrire ni lire (écran éteint) ;
 *            'I' + 24 octets = suivre la manette si le premier vaut 1, arrêter sinon.
 *
 * Manette : seule celle intégrée à la console est ouverte, en lecture seule et sans la réserver, et
 * seulement à la demande. Réponse, à chaque changement : 8 octets, x et y gauche, x et y droite
 * (-127 à 127), gâchettes gauche et droite (0 à 255), puis 16 bits de boutons (voir BUTTONS).
 *
 * Plan des registres et bus du Thor : StickLab (MIT) et le pilote Linux leds-htr3212 de ROCKNIX.
 */
#include <dirent.h>
#include <errno.h>
#include <fcntl.h>
#include <linux/i2c-dev.h>
#include <linux/i2c.h>
#include <linux/input.h>
#include <poll.h>
#include <signal.h>
#include <stddef.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/socket.h>
#include <sys/un.h>
#include <time.h>
#include <unistd.h>

#define ADDRESS 0x3c
#define CHANNELS 12
#define MESSAGE (1 + 2 * CHANNELS)
#define REG_SHUTDOWN 0x00 /* 1 = en marche */
#define REG_PWM 0x0d      /* 12 canaux : R, V, B de chaque LED */
#define REG_UPDATE 0x25   /* applique les nouvelles valeurs */
#define REG_CONTROL 0x32  /* 12 canaux : 1 = allumé */
#define REFRESH_MS 1000   /* le système AYN peut réécrire sa couleur : on remet la nôtre */
#define ACCEPT_MS 8000
#define PADS 2
#define PAD_VENDOR 0x2020
#define PAD_SCAN_MS 3000
#define PAD_SEND_MS 15

struct chip {
    int bus;
    const char *name;
    int fd;
    uint8_t sent[CHANNELS];
    int known; /* sent correspond à ce que la puce affiche */
};

static int write_register(const struct chip *chip, uint8_t reg, uint8_t value) {
    uint8_t bytes[2] = {reg, value};
    struct i2c_msg message = {.addr = ADDRESS, .flags = 0, .len = 2, .buf = bytes};
    struct i2c_rdwr_ioctl_data data = {.msgs = &message, .nmsgs = 1};
    return ioctl(chip->fd, I2C_RDWR, &data) < 0 ? -1 : 0;
}

static int wake(const struct chip *chip) {
    if (write_register(chip, REG_SHUTDOWN, 1) < 0) return -1;
    for (int i = 0; i < CHANNELS; i++)
        if (write_register(chip, REG_CONTROL + i, 1) < 0) return -1;
    return 0;
}

/* N'écrit que les canaux qui changent, sauf si [all]. */
static int show(struct chip *chip, const uint8_t *values, int all) {
    int changed = 0;
    if (!chip->known) all = 1;
    chip->known = 0;
    for (int i = 0; i < CHANNELS; i++) {
        if (!all && chip->sent[i] == values[i]) continue;
        if (write_register(chip, REG_PWM + i, values[i]) < 0) return -1;
        changed = 1;
    }
    if (changed && write_register(chip, REG_UPDATE, 0) < 0) return -1;
    memcpy(chip->sent, values, CHANNELS);
    chip->known = 1;
    return 0;
}

static int open_chip(struct chip *chip) {
    char path[64], name[32] = {0};
    snprintf(path, sizeof path, "/sys/bus/i2c/devices/%d-00%02x/name", chip->bus, ADDRESS);
    FILE *file = fopen(path, "r");
    if (!file) {
        printf("%s: %s\n", path, strerror(errno));
        return -1;
    }
    if (!fgets(name, sizeof name, file)) name[0] = 0;
    fclose(file);
    name[strcspn(name, "\n")] = 0;
    if (strcmp(name, chip->name) != 0) {
        printf("bus %d: chip '%s' instead of '%s'\n", chip->bus, name, chip->name);
        return -1;
    }
    snprintf(path, sizeof path, "/dev/i2c-%d", chip->bus);
    chip->fd = open(path, O_RDWR | O_CLOEXEC);
    if (chip->fd < 0) printf("%s: %s\n", path, strerror(errno));
    return chip->fd;
}

static int listen_on(const char *name) {
    struct sockaddr_un address = {.sun_family = AF_UNIX};
    size_t length = strlen(name);
    if (length == 0 || length > sizeof address.sun_path - 1) return -1;
    memcpy(address.sun_path + 1, name, length); /* espace de noms abstrait */
    int server = socket(AF_UNIX, SOCK_STREAM | SOCK_CLOEXEC, 0);
    socklen_t size = offsetof(struct sockaddr_un, sun_path) + 1 + length;
    /* Une instance précédente peut mettre un instant à s'arrêter. */
    for (int i = 0; i < 20; i++) {
        if (bind(server, (struct sockaddr *)&address, size) == 0) return listen(server, 1) == 0 ? server : -1;
        if (errno != EADDRINUSE) break;
        usleep(100 * 1000);
    }
    printf("socket: %s\n", strerror(errno));
    return -1;
}

static int accept_app(int server, uid_t uid) {
    struct pollfd wait = {.fd = server, .events = POLLIN};
    while (poll(&wait, 1, ACCEPT_MS) > 0) {
        int client = accept4(server, NULL, NULL, SOCK_CLOEXEC);
        if (client < 0) continue;
        struct ucred peer;
        socklen_t size = sizeof peer;
        if (getsockopt(client, SOL_SOCKET, SO_PEERCRED, &peer, &size) == 0 && peer.uid == uid) return client;
        close(client);
    }
    printf("app did not connect\n");
    return -1;
}

static long long now_ms(void) {
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    return t.tv_sec * 1000LL + t.tv_nsec / 1000000;
}

/* ---------- Manette ---------- */

static const uint16_t BUTTONS[16] = {
    BTN_SOUTH, BTN_EAST, BTN_X, BTN_Y, BTN_TL, BTN_TR, BTN_TL2, BTN_TR2,
    BTN_SELECT, BTN_START, BTN_THUMBL, BTN_THUMBR, BTN_DPAD_UP, BTN_DPAD_DOWN, BTN_DPAD_LEFT, BTN_DPAD_RIGHT,
};
static const uint16_t AXES[6] = {ABS_X, ABS_Y, ABS_Z, ABS_RZ, ABS_BRAKE, ABS_GAS};

struct pads {
    int fd[PADS];
    char path[PADS][32];
    int min[PADS][6], max[PADS][6];
    uint8_t axes[6];
    uint16_t buttons, hat; /* la croix arrive en boutons ou en axes selon le mode */
    int dirty;
    long long next_scan, next_send;
};

static void set_bit(uint16_t *bits, int index, int on) {
    if (on) *bits |= 1 << index;
    else *bits &= ~(1 << index);
}

static uint8_t normalize(int axis, int value, int min, int max) {
    if (max <= min) return 0;
    if (value < min) value = min;
    if (value > max) value = max;
    if (axis >= 4) return (value - min) * 255LL / (max - min);
    return (uint8_t)(int8_t)((value - min) * 254LL / (max - min) - 127);
}

static void pads_event(struct pads *pads, int pad, const struct input_event *event) {
    if (event->type == EV_KEY) {
        for (int i = 0; i < 16; i++)
            if (event->code == BUTTONS[i]) {
                set_bit(&pads->buttons, i, event->value != 0);
                pads->dirty = 1;
                pads->next_send = 0; /* un appui n'attend pas */
            }
    } else if (event->type == EV_ABS) {
        if (event->code == ABS_HAT0X || event->code == ABS_HAT0Y) {
            int first = event->code == ABS_HAT0Y ? 12 : 14;
            set_bit(&pads->hat, first, event->value < 0);
            set_bit(&pads->hat, first + 1, event->value > 0);
            pads->dirty = 1;
            pads->next_send = 0;
        }
        for (int i = 0; i < 6; i++)
            if (event->code == AXES[i]) {
                uint8_t value = normalize(i, event->value, pads->min[pad][i], pads->max[pad][i]);
                if (value != pads->axes[i]) pads->dirty = 1;
                pads->axes[i] = value;
            }
    }
}

static void pads_close(struct pads *pads, int pad) {
    if (pads->fd[pad] >= 0) close(pads->fd[pad]);
    pads->fd[pad] = -1;
    pads->path[pad][0] = 0;
    memset(pads->axes, 0, sizeof pads->axes);
    pads->buttons = pads->hat = 0;
    pads->dirty = 1;
}

static int is_builtin_pad(int fd) {
    struct input_id id;
    char name[64] = {0};
    if (ioctl(fd, EVIOCGID, &id) < 0 || id.vendor != PAD_VENDOR) return 0;
    if (ioctl(fd, EVIOCGNAME(sizeof name - 1), name) < 0) return 0;
    return strcmp(name, "Xbox Wireless Controller") == 0 || strcmp(name, "Odin Controller") == 0;
}

/* La manette change de nœud quand on change son mode dans les réglages AYN : on cherche régulièrement. */
static void pads_scan(struct pads *pads) {
    DIR *directory = opendir("/dev/input");
    if (!directory) return;
    struct dirent *entry;
    while ((entry = readdir(directory))) {
        if (strncmp(entry->d_name, "event", 5) != 0 || strlen(entry->d_name) > 12) continue;
        char path[32];
        snprintf(path, sizeof path, "/dev/input/%.12s", entry->d_name);
        int slot = -1, open_already = 0;
        for (int i = 0; i < PADS; i++) {
            if (pads->fd[i] < 0) slot = i;
            else if (strcmp(pads->path[i], path) == 0) open_already = 1;
        }
        if (open_already || slot < 0) continue;
        int fd = open(path, O_RDONLY | O_NONBLOCK | O_CLOEXEC);
        if (fd < 0) continue;
        if (!is_builtin_pad(fd)) {
            close(fd);
            continue;
        }
        pads->fd[slot] = fd;
        strcpy(pads->path[slot], path);
        for (int i = 0; i < 6; i++) {
            struct input_absinfo info = {0};
            if (ioctl(fd, EVIOCGABS(AXES[i]), &info) < 0) info.maximum = info.minimum = 0;
            pads->min[slot][i] = info.minimum;
            pads->max[slot][i] = info.maximum;
            if (info.maximum > info.minimum)
                pads->axes[i] = normalize(i, info.value, info.minimum, info.maximum);
        }
        pads->dirty = 1;
        printf("controller: %s\n", path);
    }
    closedir(directory);
}

static void pads_read(struct pads *pads, int pad) {
    struct input_event events[32];
    ssize_t size;
    while ((size = read(pads->fd[pad], events, sizeof events)) > 0)
        for (size_t i = 0; i < size / sizeof events[0]; i++) pads_event(pads, pad, &events[i]);
    if (size == 0 || (size < 0 && errno != EAGAIN && errno != EINTR)) pads_close(pads, pad);
}

static void pads_send(struct pads *pads, int client, long long now) {
    uint16_t buttons = pads->buttons | pads->hat;
    uint8_t message[8];
    memcpy(message, pads->axes, 6);
    message[6] = buttons & 0xff;
    message[7] = buttons >> 8;
    /* File pleine : on garde dirty, l'état le plus récent partira plus tard. */
    if (send(client, message, sizeof message, MSG_DONTWAIT | MSG_NOSIGNAL) == sizeof message) pads->dirty = 0;
    pads->next_send = now + PAD_SEND_MS;
}

/* ---------- Boucle principale ---------- */

static void serve(struct chip *chips, int client) {
    uint8_t buffer[MESSAGE * 8], colors[2 * CHANNELS] = {0};
    size_t have = 0;
    int active = 0, failed = 0, follow = 0;
    long long next_refresh = 0;
    struct pads pads = {.fd = {-1, -1}};
    for (;;) {
        int need_wake = 0, need_show = 0;
        int reading = active && follow;
        long long now = now_ms();
        if (reading && now >= pads.next_scan) {
            pads_scan(&pads);
            pads.next_scan = now + PAD_SCAN_MS;
        }
        int opened = 0;
        struct pollfd wait[1 + PADS] = {{.fd = client, .events = POLLIN}};
        for (int i = 0; i < PADS; i++) {
            if (!reading && pads.fd[i] >= 0) pads_close(&pads, i);
            if (pads.fd[i] >= 0) opened = 1;
            wait[1 + i] = (struct pollfd){.fd = pads.fd[i], .events = POLLIN}; /* fd < 0 : ignoré */
        }
        if (opened && pads.dirty && now >= pads.next_send) pads_send(&pads, client, now);

        long long until = next_refresh;
        if (reading && pads.next_scan < until) until = pads.next_scan;
        if (opened && pads.dirty && pads.next_send < until) until = pads.next_send;
        int timeout = !active ? -1 : until > now ? (int)(until - now) : 0;
        if (poll(wait, 1 + PADS, timeout) < 0) {
            if (errno == EINTR) continue;
            return;
        }
        for (int i = 0; i < PADS; i++)
            if (wait[1 + i].revents) pads_read(&pads, i);

        if (wait[0].revents) {
            ssize_t count = recv(client, buffer + have, sizeof buffer - have, 0);
            if (count <= 0) return;
            have += count;
            /* En cas de retard, seule la dernière image compte. */
            size_t position = 0;
            for (; have - position >= MESSAGE; position += MESSAGE) {
                char type = buffer[position];
                if (type == 'S') {
                    active = need_wake = need_show = 0;
                    pads.next_scan = 0; /* retrouver la manette dès le réveil */
                } else if (type == 'I') {
                    follow = buffer[position + 1] == 1;
                    pads.next_scan = 0;
                } else if (type == 'F' || type == 'W') {
                    memcpy(colors, buffer + position + 1, sizeof colors);
                    active = need_show = 1;
                    if (type == 'W') need_wake = 1;
                } else {
                    return;
                }
            }
            memmove(buffer, buffer + position, have - position);
            have -= position;
        }
        if (active && now_ms() >= next_refresh) need_wake = need_show = 1;
        if (!need_show) continue;
        /* En veille les puces ne répondent plus : on les réveille dès qu'elles reviennent. */
        int error = 0, all = need_wake || failed;
        for (int i = 0; i < 2; i++) {
            if (all && wake(&chips[i]) < 0) error = 1;
            if (!error && show(&chips[i], colors + i * CHANNELS, all) < 0) error = 1;
        }
        if (error && !failed) printf("I2C write: %s\n", strerror(errno));
        failed = error;
        if (all) next_refresh = now_ms() + REFRESH_MS;
    }
}

int main(int argc, char **argv) {
    setvbuf(stdout, NULL, _IOLBF, 0);
    if (argc != 3) return 2;
    signal(SIGPIPE, SIG_IGN);
    struct chip chips[2] = {{.bus = 3, .name = "htr3212l", .fd = -1}, {.bus = 6, .name = "htr3212r", .fd = -1}};
    if (open_chip(&chips[0]) < 0 || open_chip(&chips[1]) < 0) return 1;
    int server = listen_on(argv[1]);
    if (server < 0) return 1;
    printf("ready\n");
    int client = accept_app(server, (uid_t)strtoul(argv[2], NULL, 10));
    close(server);
    if (client < 0) return 1;
    serve(chips, client);
    return 0;
}
