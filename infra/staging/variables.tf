variable "subscription_id" {
  type        = string
  description = "Azure subscription ID for staging."
}

variable "location" {
  type        = string
  description = "Azure region with capacity and quota for the selected VM."
  default     = "denmarkeast"
}

variable "resource_group_name" {
  type    = string
  default = "rg-skillgap-staging"
}

variable "vm_name" {
  type    = string
  default = "vm-skillgap-staging"
}

variable "vm_size" {
  type    = string
  default = "Standard_B2s_v2"
}

variable "admin_username" {
  type    = string
  default = "skillgapadmin"
}

variable "ssh_public_key" {
  type        = string
  description = "SSH public key for staging administration."
}

variable "admin_cidr" {
  type        = string
  description = "Administrator's public IPv4 CIDR allowed to access SSH."
  validation {
    condition     = can(cidrhost(var.admin_cidr, 0)) && length(split(".", split("/", var.admin_cidr)[0])) == 4 && endswith(var.admin_cidr, "/32")
    error_message = "admin_cidr must be a single IPv4 address with /32 prefix."
  }
}

variable "ci_runner_cidr" {
  type        = string
  description = "Static public IPv4 CIDR of the authorized CI runner."
  validation {
    condition     = can(cidrhost(var.ci_runner_cidr, 0)) && length(split(".", split("/", var.ci_runner_cidr)[0])) == 4 && endswith(var.ci_runner_cidr, "/32")
    error_message = "ci_runner_cidr must be a single IPv4 address with /32 prefix."
  }
}
