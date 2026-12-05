/*
 * vkbd2.c —— 通用虚拟键盘 / 虚拟鼠标（uhid）
 *
 * 相比原 vkbd_enter.c（单字节固定指令）的改进：
 *   - stdin 改为「逐行文本协议」，可注入任意修饰键 + 任意 HID usage 键码组合，
 *     不再限制在 Shift / Enter / Ctrl+C 等写死的十几个键。
 *   - 一条命令可同时按下最多 6 个普通键 + 4 个修饰键（Ctrl / Shift / Alt / GUI）。
 *   - 支持「按下不释放」与「释放」，供长按类用法。
 *
 * 协议（每条命令一行，'\n' 结尾，最长 63 字节，逗号分隔）：
 *   K,<mods>,<hold_ms>,<u1>[,<u2>...]   短按组合键，hold_ms 后自动释放
 *   D,<mods>,<u1>[,<u2>...]             按下不释放（等待 U）
 *   U                                   释放所有按键
 *   M,<btn>,<hold_ms>                   鼠标按键（1=左 2=右 4=中）
 *   B,<btn>                             鼠标按键按下不释放（等待 U）
 *   H                                   心跳，不做任何事
 *
 *   <mods> 位掩码：1=左Ctrl 2=左Shift 4=左Alt 8=左GUI
 *   <uN>   为 USB HID Keyboard/Keypad usage id（0x04=A … 0x65=应用键）
 *
 * 设备以「常驻」方式挂载：进程不退出，虚拟键盘（含虚拟鼠标）始终存在，
 * 避免游戏因输入设备反复插拔重新枚举而卡顿。
 */

#include <linux/uhid.h>
#include <linux/input.h>
#include <fcntl.h>
#include <unistd.h>
#include <string.h>
#include <stdio.h>
#include <errno.h>
#include <stdint.h>
#include <stdlib.h>
#include <poll.h>
#include <time.h>

/* 标准 USB 键盘的 HID 报告描述符 */
static const uint8_t hid_keyboard_desc[] = {
    0x05, 0x01, 0x09, 0x06, 0xA1, 0x01,
    0x05, 0x07, 0x19, 0xE0, 0x29, 0xE7, 0x15, 0x00, 0x25, 0x01,
    0x75, 0x01, 0x95, 0x08, 0x81, 0x02,
    0x95, 0x01, 0x75, 0x08, 0x81, 0x01,
    0x95, 0x05, 0x75, 0x01, 0x05, 0x08, 0x19, 0x01, 0x29, 0x05,
    0x91, 0x02,
    0x95, 0x01, 0x75, 0x03, 0x91, 0x01,
    0x95, 0x06, 0x75, 0x08, 0x15, 0x00, 0x25, 0x65, 0x05, 0x07,
    0x19, 0x00, 0x29, 0x65, 0x81, 0x00,
    0xC0
};

/* 标准 USB 鼠标的 HID 报告描述符（按键3位 + X/Y 相对 + 滚轮） */
static const uint8_t hid_mouse_desc[] = {
    0x05, 0x01, 0x09, 0x02, 0xA1, 0x01,
    0x09, 0x01, 0xA1, 0x00,
    0x05, 0x09, 0x19, 0x01, 0x29, 0x03, 0x15, 0x00, 0x25, 0x01,
    0x95, 0x03, 0x75, 0x01, 0x81, 0x02,
    0x95, 0x01, 0x75, 0x05, 0x81, 0x01,
    0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x15, 0x81, 0x25, 0x7F,
    0x75, 0x08, 0x95, 0x02, 0x81, 0x06,
    0x09, 0x38, 0x95, 0x01, 0x81, 0x06,
    0xC0, 0xC0
};

static int write_event(int fd, struct uhid_event *ev) {
    ssize_t n = write(fd, ev, sizeof(*ev));
    if (n < 0) {
        perror("write /dev/uhid");
        return -1;
    }
    return 0;
}

static int send_hid_report(int fd, const uint8_t *data, uint16_t len) {
    struct uhid_event ev;
    memset(&ev, 0, sizeof(ev));
    ev.type = UHID_INPUT2;
    ev.u.input2.size = len;
    memcpy(ev.u.input2.data, data, len);
    return write_event(fd, &ev);
}

static void msleep(int ms) {
    if (ms <= 0) return;
    struct timespec ts;
    ts.tv_sec = ms / 1000;
    ts.tv_nsec = (long) (ms % 1000) * 1000000L;
    while (nanosleep(&ts, &ts) == -1 && errno == EINTR) {
        /* 被信号打断继续睡 */
    }
}

/* 创建一台 uhid 设备并等到 UHID_START，返回 fd（失败 -1） */
static int create_device(const char *name, const char *phys,
                         uint16_t vendor, uint16_t product,
                         const uint8_t *desc, size_t desc_size) {
    int fd = open("/dev/uhid", O_RDWR | O_CLOEXEC);
    if (fd < 0) {
        perror("open /dev/uhid");
        return -1;
    }
    struct uhid_event ev;
    memset(&ev, 0, sizeof(ev));
    ev.type = UHID_CREATE2;
    strncpy((char *) ev.u.create2.name, name, sizeof(ev.u.create2.name) - 1);
    strncpy((char *) ev.u.create2.phys, phys, sizeof(ev.u.create2.phys) - 1);
    ev.u.create2.rd_size = (uint16_t) desc_size;
    memcpy(ev.u.create2.rd_data, desc, desc_size);
    ev.u.create2.bus = BUS_USB;
    ev.u.create2.vendor = vendor;
    ev.u.create2.product = product;
    ev.u.create2.version = 1;
    ev.u.create2.country = 0;
    if (write_event(fd, &ev) < 0) {
        close(fd);
        return -1;
    }
    for (;;) {
        ssize_t n = read(fd, &ev, sizeof(ev));
        if (n < 0) {
            if (errno == EINTR) continue;
            perror("read /dev/uhid");
            close(fd);
            return -1;
        }
        if (ev.type == UHID_START) break;
    }
    /* 排空内核积压的 UHID_OUTPUT（LED 状态等），否则后续按键会被堵死 */
    struct pollfd pfd;
    pfd.fd = fd;
    pfd.events = POLLIN;
    while (poll(&pfd, 1, 0) > 0) {
        if (read(fd, &ev, sizeof(ev)) < 0) break;
    }
    return fd;
}

/* 一条 K 命令：按下 mods + usages，保持 hold_ms 后全部释放 */
static void do_combo(int fd, int mods, int hold, const int *usages, int n) {
    uint8_t rep[8];
    memset(rep, 0, sizeof(rep));
    rep[0] = (uint8_t) mods;
    int i;
    for (i = 0; i < n && i < 6; i++) {
        rep[2 + i] = (uint8_t) usages[i];
    }
    send_hid_report(fd, rep, sizeof(rep));
    msleep(hold);
    uint8_t zero[8];
    memset(zero, 0, sizeof(zero));
    send_hid_report(fd, zero, sizeof(zero));
}

/* 处理一行命令 */
static void handle_line(int kfd, int mfd, char *line) {
    char *f[16];
    int nf = 0;
    char *p = line;
    f[nf++] = p;
    while (*p != '\0') {
        if (*p == ',') {
            *p = '\0';
            if (nf >= 16) break;
            f[nf++] = p + 1;
        }
        p++;
    }
    if (nf < 1) return;
    char cmd = f[0][0];

    if (cmd == 'K' && nf >= 4) {
        int mods = atoi(f[1]);
        int hold = atoi(f[2]);
        if (hold < 1) hold = 120;
        if (hold > 2000) hold = 2000;
        int usages[6];
        int n = 0;
        int i;
        for (i = 3; i < nf && n < 6; i++) {
            int u = atoi(f[i]);
            if (u > 0) usages[n++] = u;
        }
        if (n > 0 || mods > 0) {
            do_combo(kfd, mods, hold, usages, n);
        }
    } else if (cmd == 'D' && nf >= 3) {
        int mods = atoi(f[1]);
        int usages[6];
        int n = 0;
        int i;
        for (i = 2; i < nf && n < 6; i++) {
            int u = atoi(f[i]);
            if (u > 0) usages[n++] = u;
        }
        uint8_t rep[8];
        memset(rep, 0, sizeof(rep));
        rep[0] = (uint8_t) mods;
        for (i = 0; i < n && i < 6; i++) rep[2 + i] = (uint8_t) usages[i];
        send_hid_report(kfd, rep, sizeof(rep));
    } else if (cmd == 'U') {
        uint8_t zero[8];
        memset(zero, 0, sizeof(zero));
        send_hid_report(kfd, zero, sizeof(zero));
        uint8_t mzero[4];
        memset(mzero, 0, sizeof(mzero));
        send_hid_report(mfd, mzero, sizeof(mzero));
    } else if (cmd == 'M' && nf >= 3) {
        int btn = atoi(f[1]);
        int hold = atoi(f[2]);
        if (hold < 1) hold = 120;
        if (hold > 2000) hold = 2000;
        uint8_t rep[4];
        memset(rep, 0, sizeof(rep));
        rep[0] = (uint8_t) (btn & 0x07);
        send_hid_report(mfd, rep, sizeof(rep));
        msleep(hold);
        uint8_t zero[4];
        memset(zero, 0, sizeof(zero));
        send_hid_report(mfd, zero, sizeof(zero));
    } else if (cmd == 'B' && nf >= 2) {
        /* 鼠标键按下不释放，等 U 释放（"按住切换"用） */
        int btn = atoi(f[1]);
        uint8_t rep[4];
        memset(rep, 0, sizeof(rep));
        rep[0] = (uint8_t) (btn & 0x07);
        send_hid_report(mfd, rep, sizeof(rep));
    }
    /* 'H' 或未知命令：什么都不做 */
}

int main(void) {
    int kfd = create_device("Virtual Keyboard", "uhid/vkbd",
                            0x1234, 0x5678,
                            hid_keyboard_desc, sizeof(hid_keyboard_desc));
    if (kfd < 0) return 1;

    int mfd = create_device("Virtual Mouse", "uhid/vmouse",
                            0x1234, 0x5679,
                            hid_mouse_desc, sizeof(hid_mouse_desc));
    if (mfd < 0) {
        close(kfd);
        return 1;
    }

    /* 先发一个空报告激活通道 */
    uint8_t empty_report[8] = {0};
    send_hid_report(kfd, empty_report, sizeof(empty_report));
    uint8_t mouse_empty[4] = {0};
    send_hid_report(mfd, mouse_empty, sizeof(mouse_empty));
    msleep(50);

    printf("READY\n");
    fflush(stdout);

    char buf[64];
    int len = 0;
    char ch;
    while (read(STDIN_FILENO, &ch, 1) > 0) {
        if (ch == '\n' || ch == '\r') {
            if (len > 0) {
                buf[len] = '\0';
                handle_line(kfd, mfd, buf);
                printf("OK\n");
                fflush(stdout);
                len = 0;
            }
            continue;
        }
        if (len >= (int) sizeof(buf) - 1) {
            /* 超长命令直接丢弃 */
            buf[len] = '\0';
            handle_line(kfd, mfd, buf);
            printf("OK\n");
            fflush(stdout);
            len = 0;
            continue;
        }
        buf[len++] = ch;
    }

    /* stdin EOF → 销毁虚拟键盘与虚拟鼠标 */
    struct uhid_event ev;
    memset(&ev, 0, sizeof(ev));
    ev.type = UHID_DESTROY;
    write_event(kfd, &ev);
    write_event(mfd, &ev);
    close(kfd);
    close(mfd);
    return 0;
}
