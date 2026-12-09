/*
 * Win64 smoke test for the Windows runtime. A local dialog checks that a
 * guest window renders and accepts input. No files, network or registry.
 */
.set image_base, 0x140000000

.text
.globl tung_smoke_start
tung_smoke_start:
    subq $40, %rsp                 /* Win64 shadow space and stack alignment */
    xorl %ecx, %ecx                /* Parent HWND = null */
    leaq message(%rip), %rdx
    leaq caption(%rip), %r8
    xorl %r9d, %r9d                /* MB_OK */
    call *message_box_iat(%rip)
    xorl %ecx, %ecx
    cmpl $1, %eax                  /* IDOK */
    setne %cl
    call *exit_process_iat(%rip)
    ud2                           /* ExitProcess is not expected to return */

.section .rdata,"a"
message:
    .string "Tung Player display test. Tap OK to complete."
caption:
    .string "Tung Player Windows smoke test"

.section .idata$2,"a"
    .long user32_lookup - image_base, 0, 0, user32_name - image_base, message_box_iat - image_base
    .long kernel32_lookup - image_base, 0, 0, kernel32_name - image_base, exit_process_iat - image_base

.section .idata$4,"a"
.balign 8
user32_lookup:
    .quad message_box_import - image_base, 0
kernel32_lookup:
    .quad exit_process_import - image_base, 0

.section .idata$5,"aw"
.balign 8
message_box_iat:
    .quad message_box_import - image_base, 0
exit_process_iat:
    .quad exit_process_import - image_base, 0

.section .idata$6,"a"
.balign 2
message_box_import:
    .short 0
    .string "MessageBoxA"
.balign 2
exit_process_import:
    .short 0
    .string "ExitProcess"

.section .idata$7,"a"
user32_name:
    .string "USER32.dll"
kernel32_name:
    .string "KERNEL32.dll"
